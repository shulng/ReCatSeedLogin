package cc.baka9.catseedlogin.bukkit.application;

import cc.baka9.catseedlogin.bukkit.util.PasswordHelper;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.util.ValidationUtil;

/** 玩家管理子命令应用服务：删除账号、强制关闭两步验证、重置密码。 */
public final class AdminPlayerApplicationService {
  private final Port port;

  public AdminPlayerApplicationService(Port port) {
    this.port = port;
  }

  /** 管理命令的纯文本消息出口。 */
  @FunctionalInterface
  public interface MessageSink {
    void sendMessage(String message);
  }

  /** 管理玩家命令用例依赖的平台能力端口。 */
  public interface Port {
    LoginPlayer findCachedAccount(String name);

    void deleteAccount(String name);

    void addAccount(LoginPlayer loginPlayer);

    void updateAccount(LoginPlayer loginPlayer);

    void refreshCache(String name);

    void removeLogin(LoginPlayer loginPlayer);

    void runAsync(Runnable task);

    void runSync(Runnable task);

    ApplicationPlayer findOnlineExact(String name);

    ApplicationPlayer findOnline(String name);

    boolean disableTwoFactorByAdmin(String name, LoginPlayer loginPlayer);

    void kickPlayer(ApplicationPlayer player, String message);

    boolean isCanTpSpawnLocation();

    void teleportToSpawn(ApplicationPlayer player);

    boolean isProtocolAvailable();

    void sendBlankInventory(ApplicationPlayer player);
  }

  public boolean delPlayer(MessageSink sender, String name) {
    LoginPlayer loginPlayer = port.findCachedAccount(name);
    if (loginPlayer == null) {
      sender.sendMessage(MessageKey.ACCOUNT_NOT_EXISTS.get(name));
      return true;
    }
    port.runAsync(() -> {
      try {
        port.deleteAccount(loginPlayer.getName());
        port.refreshCache(loginPlayer.getName());
        port.removeLogin(loginPlayer);
        sender.sendMessage(MessageKey.ACCOUNT_DELETED.get(loginPlayer.getName()));
        port.runSync(() -> {
          ApplicationPlayer player = port.findOnlineExact(loginPlayer.getName());
          if (player != null && player.isOnline()) {
            port.kickPlayer(player, MessageKey.ACCOUNT_DELETED_KICK.get());
          }
        });
      } catch (Exception e) {
        sender.sendMessage(MessageKey.DATABASE_ERROR.get());
        e.printStackTrace();
      }
    });
    return true;
  }

  public boolean twoFactorDisable(MessageSink sender, String name) {
    LoginPlayer loginPlayer = port.findCachedAccount(name);
    if (loginPlayer == null) {
      sender.sendMessage(MessageKey.ACCOUNT_NOT_EXISTS.get(name));
      return true;
    }
    if (!port.disableTwoFactorByAdmin(name, loginPlayer)) {
      sender.sendMessage(MessageKey.ADMIN_2FA_NOT_ENABLED.get(name));
      return true;
    }
    sender.sendMessage(MessageKey.ADMIN_2FA_DISABLED.get(name));
    ApplicationPlayer target = port.findOnlineExact(name);
    if (target != null && target.isOnline()) {
      target.sendMessage(MessageKey.TWO_FACTOR_DISABLED_BY_ADMIN.get());
    }
    return true;
  }

  public boolean setPwd(MessageSink sender, String name, String password) {
    if (ValidationUtil.isPasswordTooSimple(password)) {
      sender.sendMessage(MessageKey.PASSWORD_TOO_SIMPLE_MSG.get());
      return true;
    }
    sender.sendMessage(MessageKey.SETTING_PASSWORD.get());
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
      sender.sendMessage(MessageKey.ACCOUNT_NOT_EXISTS_REGISTERED.get());
    } catch (Exception e) {
      sender.sendMessage(MessageKey.DATABASE_ERROR.get());
      e.printStackTrace();
    }
  }

  private void setPwdUpdateExisting(
      MessageSink sender, LoginPlayer loginPlayer, String password) {
    try {
      LoginPlayer copy = PasswordHelper.updatePassword(loginPlayer, password);
      port.updateAccount(copy);
      port.refreshCache(copy.getName());
      port.removeLogin(loginPlayer);
      sender.sendMessage(MessageKey.PASSWORD_SET_MSG.get(loginPlayer.getName()));
      port.runSync(() -> notifyPlayerPasswordChanged(loginPlayer));
    } catch (Exception e) {
      sender.sendMessage(MessageKey.DATABASE_ERROR.get());
      e.printStackTrace();
    }
  }

  private void notifyPlayerPasswordChanged(LoginPlayer loginPlayer) {
    ApplicationPlayer player = port.findOnline(loginPlayer.getName());
    if (player == null || !player.isOnline()) {
      return;
    }
    player.sendMessage(MessageKey.PASSWORD_RESET_BY_ADMIN.get());
    if (!port.isCanTpSpawnLocation()) {
      return;
    }
    port.teleportToSpawn(player);
    if (port.isProtocolAvailable()) {
      port.sendBlankInventory(player);
    }
  }
}
