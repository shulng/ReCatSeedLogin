package cc.baka9.catseedlogin.bukkit.application;

import cc.baka9.catseedlogin.bukkit.util.PasswordHelper;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.util.Crypt;
import cc.baka9.catseedlogin.common.util.ValidationUtil;

/** 修改密码用例：校验旧密码、更新账号并在成功后通知在线玩家。 */
public final class ChangePasswordApplicationService {
  private final Port port;
  private final MessageResolver messageResolver;

  public ChangePasswordApplicationService(Port port, MessageResolver messageResolver) {
    this.port = port;
    this.messageResolver = messageResolver;
  }

  /** 修改密码用例依赖的平台能力端口。 */
  public interface Port
      extends AccountCachePort.Updater,
          AccountCachePort.Readiness,
          TaskDispatchPort.Sync,
          PostLoginEffectPort,
          LoginStatePort,
          LoginStatePort.BedrockBypass,
          OnlinePlayerPort.ByUniqueId {
    void saveLocation(ApplicationPlayer player);
  }

  public boolean changePassword(
      ApplicationPlayer player, String oldPassword, String newPassword, String confirmPassword) {
    String name = player.getName();
    if (port.isBedrockLoginBypass(player)) {
      return true;
    }
    LoginPlayer loginPlayer = port.findCachedAccount(name);
    if (loginPlayer == null) {
      player.sendMessage(messageResolver.resolve(MessageKey.CHANGEPASSWORD_NOREGISTER));
      return true;
    }
    if (!port.isLogin(name)) {
      player.sendMessage(messageResolver.resolve(MessageKey.CHANGEPASSWORD_NOLOGIN));
      return true;
    }
    if (!Crypt.match(name, oldPassword, loginPlayer.getPassword().trim())) {
      player.sendMessage(messageResolver.resolve(MessageKey.CHANGEPASSWORD_OLDPASSWORD_INCORRECT));
      return true;
    }
    if (!newPassword.equals(confirmPassword)) {
      player.sendMessage(messageResolver.resolve(MessageKey.CHANGEPASSWORD_PASSWORD_CONFIRM_FAIL));
      return true;
    }
    if (ValidationUtil.isPasswordTooSimple(newPassword)) {
      player.sendMessage(messageResolver.resolve(MessageKey.COMMON_PASSWORD_SO_SIMPLE));
      return true;
    }
    if (!port.isCacheLoaded()) {
      return true;
    }
    player.sendMessage(messageResolver.resolve(MessageKey.CHANGING_PASSWORD));
    port.runAsync(() -> executePasswordChange(player, loginPlayer, newPassword));
    return true;
  }

  private void executePasswordChange(
      ApplicationPlayer player, LoginPlayer loginPlayer, String newPassword) {
    try {
      LoginPlayer copy = PasswordHelper.updatePassword(loginPlayer, newPassword);
      port.updateAccount(copy);
      port.refreshCache(copy.getName());
      port.removeLogin(loginPlayer);
      port.runSync(() -> notifyChangeSuccess(player));
    } catch (Exception e) {
      e.printStackTrace();
      player.sendMessage(messageResolver.resolve(MessageKey.INTERNAL_ERROR));
    }
  }

  private void notifyChangeSuccess(ApplicationPlayer player) {
    ApplicationPlayer online = port.findOnline(player.getUniqueId());
    if (online == null || !online.isOnline()) {
      return;
    }
    online.sendMessage(messageResolver.resolve(MessageKey.CHANGEPASSWORD_SUCCESS));
    port.saveLocation(online);
    if (!port.isCanTpSpawnLocation()) {
      return;
    }
    port.teleportToSpawn(online);
    if (port.isProtocolAvailable()) {
      port.sendBlankInventory(online);
    }
  }
}
