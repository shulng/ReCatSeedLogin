package cc.baka9.catseedlogin.bukkit.command.admin;

import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.bukkit.location.LocationService;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.bukkit.platform.PlayerDirectory;
import cc.baka9.catseedlogin.bukkit.protocol.ProtocolBridge;
import cc.baka9.catseedlogin.bukkit.scheduling.PluginScheduler;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorService;
import cc.baka9.catseedlogin.bukkit.util.PasswordHelper;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.repository.AccountRepository;
import cc.baka9.catseedlogin.common.util.ValidationUtil;
import java.util.logging.Logger;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** 玩家管理子命令：删除玩家、重置密码、强制关闭两步验证。 */
public final class AdminPlayerCommand implements AdminSubCommand {
  private final LoginPolicySettings settings;
  private final PlayerCache cache;
  private final LoginSessions sessions;
  private final AccountRepository accounts;
  private final TwoFactorService twoFactorService;
  private final LocationService locations;
  private final ProtocolBridge protocol;
  private final PluginScheduler scheduler;
  private final Logger logger;
  private final PlayerDirectory players;

  public AdminPlayerCommand(
      LoginPolicySettings settings,
      PlayerCache cache,
      LoginSessions sessions,
      AccountRepository accounts,
      TwoFactorService twoFactorService,
      LocationService locations,
      ProtocolBridge protocol,
      PluginScheduler scheduler,
      Logger logger,
      PlayerDirectory players) {
    this.settings = settings;
    this.cache = cache;
    this.sessions = sessions;
    this.accounts = accounts;
    this.twoFactorService = twoFactorService;
    this.locations = locations;
    this.protocol = protocol;
    this.scheduler = scheduler;
    this.logger = logger;
    this.players = players;
  }

  @Override
  public boolean execute(CommandSender sender, String[] args) {
    return delPlayer(sender, args) || twoFactorDisable(sender, args) || setPwd(sender, args);
  }

  private boolean delPlayer(CommandSender sender, String[] args) {
    if (args.length < 2 || !args[0].equalsIgnoreCase("delplayer")) {
      return false;
    }
    String name = args[1];
    LoginPlayer loginPlayer = cache.getIgnoreCase(name);
    if (loginPlayer == null) {
      sender.sendMessage(MessageKey.ACCOUNT_NOT_EXISTS.get(name));
      return true;
    }
    scheduler.runTaskAsync(() -> {
      try {
        accounts.delete(loginPlayer.getName());
        cache.refresh(loginPlayer.getName());
        sessions.remove(loginPlayer);
        sender.sendMessage(MessageKey.ACCOUNT_DELETED.get(loginPlayer.getName()));
        scheduler.runTask(() -> {
          Player player = players.getPlayerExact(loginPlayer.getName());
          if (player != null && player.isOnline()) {
            player.kickPlayer(MessageKey.ACCOUNT_DELETED_KICK.get());
          }
        });
      } catch (Exception e) {
        sender.sendMessage(MessageKey.DATABASE_ERROR.get());
        e.printStackTrace();
      }
    });
    return true;
  }

  private boolean twoFactorDisable(CommandSender sender, String[] args) {
    if (args.length < 2 || !args[0].equalsIgnoreCase("2fadisable")) {
      return false;
    }
    String name = args[1];
    LoginPlayer loginPlayer = cache.getIgnoreCase(name);
    if (loginPlayer == null) {
      sender.sendMessage(MessageKey.ACCOUNT_NOT_EXISTS.get(name));
      return true;
    }
    if (!twoFactorService.disableByAdmin(name, loginPlayer)) {
      sender.sendMessage(MessageKey.ADMIN_2FA_NOT_ENABLED.get(name));
      return true;
    }
    sender.sendMessage(MessageKey.ADMIN_2FA_DISABLED.get(name));
    Player target = players.getPlayerExact(name);
    if (target != null && target.isOnline()) {
      target.sendMessage(MessageKey.TWO_FACTOR_DISABLED_BY_ADMIN.get());
    }
    return true;
  }

  private boolean setPwd(CommandSender sender, String[] args) {
    if (args.length < 3 || !args[0].equalsIgnoreCase("setpwd")) {
      return false;
    }
    String name = args[1];
    String password = args[2];
    if (ValidationUtil.isPasswordTooSimple(password)) {
      sender.sendMessage(MessageKey.PASSWORD_TOO_SIMPLE_MSG.get());
      return true;
    }
    sender.sendMessage(MessageKey.SETTING_PASSWORD.get());
    scheduler.runTaskAsync(() -> setPwdLookup(sender, name, password));
    return true;
  }

  private void setPwdLookup(CommandSender sender, String name, String password) {
    LoginPlayer loginPlayer = cache.getIgnoreCase(name);
    if (loginPlayer == null) {
      setPwdRegisterNew(sender, name, password);
    } else {
      setPwdUpdateExisting(sender, loginPlayer, password);
    }
  }

  private void setPwdRegisterNew(CommandSender sender, String name, String password) {
    try {
      LoginPlayer loginPlayer = PasswordHelper.registerNewPlayer(name, password);
      accounts.add(loginPlayer);
      cache.refresh(loginPlayer.getName());
      sender.sendMessage(MessageKey.ACCOUNT_NOT_EXISTS_REGISTERED.get());
    } catch (Exception e) {
      sender.sendMessage(MessageKey.DATABASE_ERROR.get());
      e.printStackTrace();
    }
  }

  private void setPwdUpdateExisting(
      CommandSender sender, LoginPlayer loginPlayer, String password) {
    try {
      LoginPlayer copy = PasswordHelper.updatePassword(loginPlayer, password);
      accounts.update(copy);
      cache.refresh(copy.getName());
      sessions.remove(loginPlayer);
      sender.sendMessage(MessageKey.PASSWORD_SET_MSG.get(loginPlayer.getName()));
      scheduler.runTask(() -> notifyPlayerPasswordChanged(loginPlayer));
    } catch (Exception e) {
      sender.sendMessage(MessageKey.DATABASE_ERROR.get());
      e.printStackTrace();
    }
  }

  private void notifyPlayerPasswordChanged(LoginPlayer loginPlayer) {
    Player player = players.getPlayer(loginPlayer.getName());
    if (player == null || !player.isOnline()) {
      return;
    }
    player.sendMessage(MessageKey.PASSWORD_RESET_BY_ADMIN.get());
    if (!settings.isCanTpSpawnLocation()) {
      return;
    }
    scheduler.teleport(player, locations.spawnLocation());
    if (protocol.isAvailable()) {
      protocol.sendBlankInventory(player);
    }
  }
}
