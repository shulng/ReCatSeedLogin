package cc.baka9.catseedlogin.bukkit.application;

import cc.baka9.catseedlogin.bukkit.util.PasswordHelper;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.util.Crypt;
import cc.baka9.catseedlogin.common.util.ValidationUtil;
import java.util.UUID;

/** 修改密码用例：校验旧密码、更新账号并在成功后通知在线玩家。 */
public final class ChangePasswordApplicationService {
  private final Port port;

  public ChangePasswordApplicationService(Port port) {
    this.port = port;
  }

  /** 修改密码用例依赖的平台能力端口。 */
  public interface Port {
    boolean isBedrockLoginBypass(ApplicationPlayer player);

    LoginPlayer findCachedAccount(String name);

    boolean isLogin(String name);

    boolean isCacheLoaded();

    void updateAccount(LoginPlayer loginPlayer);

    void refreshCache(String name);

    void removeLogin(LoginPlayer loginPlayer);

    void runAsync(Runnable task);

    void runSync(Runnable task);

    ApplicationPlayer findOnline(UUID uniqueId);

    void saveLocation(ApplicationPlayer player);

    boolean isCanTpSpawnLocation();

    void teleportToSpawn(ApplicationPlayer player);

    boolean isProtocolAvailable();

    void sendBlankInventory(ApplicationPlayer player);
  }

  public boolean changePassword(
      ApplicationPlayer player,
      String oldPassword,
      String newPassword,
      String confirmPassword) {
    String name = player.getName();
    if (port.isBedrockLoginBypass(player)) {
      return true;
    }
    LoginPlayer loginPlayer = port.findCachedAccount(name);
    if (loginPlayer == null) {
      player.sendMessage(MessageKey.CHANGEPASSWORD_NOREGISTER.get());
      return true;
    }
    if (!port.isLogin(name)) {
      player.sendMessage(MessageKey.CHANGEPASSWORD_NOLOGIN.get());
      return true;
    }
    if (!Crypt.match(name, oldPassword, loginPlayer.getPassword().trim())) {
      player.sendMessage(MessageKey.CHANGEPASSWORD_OLDPASSWORD_INCORRECT.get());
      return true;
    }
    if (!newPassword.equals(confirmPassword)) {
      player.sendMessage(MessageKey.CHANGEPASSWORD_PASSWORD_CONFIRM_FAIL.get());
      return true;
    }
    if (ValidationUtil.isPasswordTooSimple(newPassword)) {
      player.sendMessage(MessageKey.COMMON_PASSWORD_SO_SIMPLE.get());
      return true;
    }
    if (!port.isCacheLoaded()) {
      return true;
    }
    player.sendMessage(MessageKey.CHANGING_PASSWORD.get());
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
      player.sendMessage(MessageKey.INTERNAL_ERROR.get());
    }
  }

  private void notifyChangeSuccess(ApplicationPlayer player) {
    ApplicationPlayer online = port.findOnline(player.getUniqueId());
    if (online == null || !online.isOnline()) {
      return;
    }
    online.sendMessage(MessageKey.CHANGEPASSWORD_SUCCESS.get());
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
