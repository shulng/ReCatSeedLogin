package cc.baka9.catseedlogin.bukkit.application;

import cc.baka9.catseedlogin.bukkit.util.PasswordHelper;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.util.ValidationUtil;

/** 玩家管理子命令应用服务：删除账号、强制关闭两步验证、重置密码。 */
public final class AdminPlayerApplicationService {
  private final Port port;
  private final MessageResolver messageResolver;

  public AdminPlayerApplicationService(Port port, MessageResolver messageResolver) {
    this.port = port;
    this.messageResolver = messageResolver;
  }

  /** 管理玩家命令用例依赖的平台能力端口。 */
  public interface Port
      extends AccountCachePort.Updater,
          AccountCachePort.Registration,
          TaskDispatchPort.Sync,
          PostLoginEffectPort,
          OnlinePlayerPort,
          OnlinePlayerPort.Kick {
    void deleteAccount(String name);

    ApplicationPlayer findOnlineExact(String name);

    boolean disableTwoFactorByAdmin(String name, LoginPlayer loginPlayer);
  }

  public boolean delPlayer(MessageSink sender, String name) {
    LoginPlayer loginPlayer = port.findCachedAccount(name);
    if (loginPlayer == null) {
      sender.sendMessage(messageResolver.resolve(MessageKey.ACCOUNT_NOT_EXISTS, name));
      return true;
    }
    port.runAsync(
        () -> {
          try {
            port.deleteAccount(loginPlayer.getName());
            port.refreshCache(loginPlayer.getName());
            port.removeLogin(loginPlayer);
            sender.sendMessage(
                messageResolver.resolve(MessageKey.ACCOUNT_DELETED, loginPlayer.getName()));
            port.runSync(
                () -> {
                  ApplicationPlayer player = port.findOnlineExact(loginPlayer.getName());
                  if (player != null && player.isOnline()) {
                    port.kickPlayer(
                        player, messageResolver.resolve(MessageKey.ACCOUNT_DELETED_KICK));
                  }
                });
          } catch (Exception e) {
            sender.sendMessage(messageResolver.resolve(MessageKey.DATABASE_ERROR));
            e.printStackTrace();
          }
        });
    return true;
  }

  public boolean twoFactorDisable(MessageSink sender, String name) {
    LoginPlayer loginPlayer = port.findCachedAccount(name);
    if (loginPlayer == null) {
      sender.sendMessage(messageResolver.resolve(MessageKey.ACCOUNT_NOT_EXISTS, name));
      return true;
    }
    if (!port.disableTwoFactorByAdmin(name, loginPlayer)) {
      sender.sendMessage(messageResolver.resolve(MessageKey.ADMIN_2FA_NOT_ENABLED, name));
      return true;
    }
    sender.sendMessage(messageResolver.resolve(MessageKey.ADMIN_2FA_DISABLED, name));
    ApplicationPlayer target = port.findOnlineExact(name);
    if (target != null && target.isOnline()) {
      target.sendMessage(messageResolver.resolve(MessageKey.TWO_FACTOR_DISABLED_BY_ADMIN));
    }
    return true;
  }

  public boolean setPwd(MessageSink sender, String name, String password) {
    if (ValidationUtil.isPasswordTooSimple(password)) {
      sender.sendMessage(messageResolver.resolve(MessageKey.PASSWORD_TOO_SIMPLE_MSG));
      return true;
    }
    sender.sendMessage(messageResolver.resolve(MessageKey.SETTING_PASSWORD));
    port.runAsync(() -> setPwdLookup(sender, name, password));
    return true;
  }

  private void setPwdLookup(MessageSink sender, String name, String password) {
    LoginPlayer loginPlayer = port.findCachedAccount(name);
    if (loginPlayer == null) {
      setPwdRegisterNew(sender, name, password);
    } else {
      setPwdUpdateExisting(sender, loginPlayer, password);
    }
  }

  private void setPwdRegisterNew(MessageSink sender, String name, String password) {
    try {
      LoginPlayer loginPlayer = PasswordHelper.registerNewPlayer(name, password);
      port.addAccount(loginPlayer);
      port.refreshCache(loginPlayer.getName());
      sender.sendMessage(messageResolver.resolve(MessageKey.ACCOUNT_NOT_EXISTS_REGISTERED));
    } catch (Exception e) {
      sender.sendMessage(messageResolver.resolve(MessageKey.DATABASE_ERROR));
      e.printStackTrace();
    }
  }

  private void setPwdUpdateExisting(MessageSink sender, LoginPlayer loginPlayer, String password) {
    try {
      LoginPlayer copy = PasswordHelper.updatePassword(loginPlayer, password);
      port.updateAccount(copy);
      port.refreshCache(copy.getName());
      port.removeLogin(loginPlayer);
      sender.sendMessage(
          messageResolver.resolve(MessageKey.PASSWORD_SET_MSG, loginPlayer.getName()));
      port.runSync(() -> notifyPlayerPasswordChanged(loginPlayer));
    } catch (Exception e) {
      sender.sendMessage(messageResolver.resolve(MessageKey.DATABASE_ERROR));
      e.printStackTrace();
    }
  }

  private void notifyPlayerPasswordChanged(LoginPlayer loginPlayer) {
    ApplicationPlayer player = port.findOnline(loginPlayer.getName());
    if (player == null || !player.isOnline()) {
      return;
    }
    player.sendMessage(messageResolver.resolve(MessageKey.PASSWORD_RESET_BY_ADMIN));
    if (!port.isCanTpSpawnLocation()) {
      return;
    }
    port.teleportToSpawn(player);
    if (port.isProtocolAvailable()) {
      port.sendBlankInventory(player);
    }
  }
}
