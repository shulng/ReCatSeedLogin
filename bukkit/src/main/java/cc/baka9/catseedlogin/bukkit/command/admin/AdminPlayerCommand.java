package cc.baka9.catseedlogin.bukkit.command.admin;

import cc.baka9.catseedlogin.bukkit.Cache;
import cc.baka9.catseedlogin.bukkit.CatScheduler;
import cc.baka9.catseedlogin.bukkit.Config;
import cc.baka9.catseedlogin.bukkit.PluginContext;
import cc.baka9.catseedlogin.bukkit.object.LoginPlayer;
import cc.baka9.catseedlogin.bukkit.object.LoginPlayerHelper;
import cc.baka9.catseedlogin.bukkit.object.TwoFactorState;
import cc.baka9.catseedlogin.bukkit.util.PasswordHelper;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.util.ValidationUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** 玩家管理子命令：删除玩家、重置密码、强制关闭两步验证。 */
public final class AdminPlayerCommand implements AdminSubCommand {

  @Override
  public boolean execute(CommandSender sender, String[] args) {
    return delPlayer(sender, args) || twoFactorDisable(sender, args) || setPwd(sender, args);
  }

  private boolean delPlayer(CommandSender sender, String[] args) {
    if (args.length < 2 || !args[0].equalsIgnoreCase("delplayer")) return false;
    String name = args[1];
    LoginPlayer lp = Cache.getIgnoreCase(name);
    if (lp == null) {
      sender.sendMessage(MessageKey.ACCOUNT_NOT_EXISTS.get(name));
      return true;
    }
    delPlayerAsync(sender, lp);
    return true;
  }

  private void delPlayerAsync(CommandSender sender, LoginPlayer lp) {
    CatScheduler.runTaskAsync(
        () -> {
          try {
            PluginContext.getSql().del(lp.getName());
            Cache.refresh(lp.getName());
            LoginPlayerHelper.remove(lp);
            sender.sendMessage(MessageKey.ACCOUNT_DELETED.get(lp.getName()));
            kickPlayerIfOnline(lp.getName());
          } catch (Exception e) {
            sender.sendMessage(MessageKey.DATABASE_ERROR.get());
            e.printStackTrace();
          }
        });
  }

  private static void kickPlayerIfOnline(String name) {
    CatScheduler.runTask(
        () -> {
          Player p = Bukkit.getPlayerExact(name);
          if (p != null && p.isOnline()) {
            p.kickPlayer(MessageKey.ACCOUNT_DELETED_KICK.get());
          }
        });
  }

  /**
   * 管理员兜底：玩家验证器和恢复码全丢时，强制关闭其两步验证。
   *
   * <p>这是绕过玩家本人验证的唯一入口，因此挂在管理指令下、复用现有的管理权限节点。
   */
  private boolean twoFactorDisable(CommandSender sender, String[] args) {
    if (args.length < 2 || !args[0].equalsIgnoreCase("2fadisable")) return false;
    String name = args[1];
    LoginPlayer lp = Cache.getIgnoreCase(name);
    if (lp == null) {
      sender.sendMessage(MessageKey.ACCOUNT_NOT_EXISTS.get(name));
      return true;
    }
    if (!lp.isTotpEnabled()) {
      sender.sendMessage(MessageKey.ADMIN_2FA_NOT_ENABLED.get(name));
      return true;
    }
    PluginContext.getSql().updateTotpSecret(name, null);
    PluginContext.getSql().updateTotpEnabled(name, false);
    PluginContext.getSql().invalidateRecoveryCodes(name);
    Cache.refresh(name);
    TwoFactorState.removePendingLogin(name);
    sender.sendMessage(MessageKey.ADMIN_2FA_DISABLED.get(name));
    Player target = Bukkit.getPlayerExact(name);
    if (target != null && target.isOnline()) {
      target.sendMessage(MessageKey.TWO_FACTOR_DISABLED_BY_ADMIN.get());
    }
    return true;
  }

  private boolean setPwd(CommandSender sender, String[] args) {
    if (args.length < 3 || !args[0].equalsIgnoreCase("setpwd")) return false;
    String name = args[1], pwd = args[2];
    if (ValidationUtil.isPasswordTooSimple(pwd)) {
      sender.sendMessage(MessageKey.PASSWORD_TOO_SIMPLE_MSG.get());
      return true;
    }
    sender.sendMessage(MessageKey.SETTING_PASSWORD.get());
    CatScheduler.runTaskAsync(() -> setPwdLookup(sender, name, pwd));
    return true;
  }

  private void setPwdLookup(CommandSender sender, String name, String pwd) {
    LoginPlayer lp = Cache.getIgnoreCase(name);
    if (lp == null) {
      setPwdRegisterNew(sender, name, pwd);
    } else {
      setPwdUpdateExisting(sender, lp, pwd);
    }
  }

  private void setPwdRegisterNew(CommandSender sender, String name, String pwd) {
    try {
      LoginPlayer lp = PasswordHelper.registerNewPlayer(name, pwd);
      PluginContext.getSql().add(lp);
      Cache.refresh(lp.getName());
      sender.sendMessage(MessageKey.ACCOUNT_NOT_EXISTS_REGISTERED.get());
    } catch (Exception e) {
      sender.sendMessage(MessageKey.DATABASE_ERROR.get());
      e.printStackTrace();
    }
  }

  private void setPwdUpdateExisting(CommandSender sender, LoginPlayer lp, String pwd) {
    try {
      LoginPlayer copy = PasswordHelper.updatePassword(lp, pwd);
      PluginContext.getSql().edit(copy);
      Cache.refresh(copy.getName());
      LoginPlayerHelper.remove(lp);
      sender.sendMessage(MessageKey.PASSWORD_SET_MSG.get(lp.getName()));
      notifyPlayerPasswordChanged(lp);
    } catch (Exception e) {
      sender.sendMessage(MessageKey.DATABASE_ERROR.get());
      e.printStackTrace();
    }
  }

  private void notifyPlayerPasswordChanged(LoginPlayer lp) {
    CatScheduler.runTask(
        () -> {
          Player p = Bukkit.getPlayer(lp.getName());
          if (p == null || !p.isOnline()) return;
          p.sendMessage(MessageKey.PASSWORD_RESET_BY_ADMIN.get());
          if (!Config.Settings.CanTpSpawnLocation) return;
          CatScheduler.teleport(p, Config.Settings.SpawnLocation);
          if (PluginContext.isLoadProtocolLib()) {
            LoginPlayerHelper.sendBlankInventoryPacket(p);
          }
        });
  }
}
