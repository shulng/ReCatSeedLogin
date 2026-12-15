package cc.baka9.catseedlogin.bukkit.command;

import cc.baka9.catseedlogin.bukkit.config.EmailSettings;
import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.bukkit.config.TwoFactorSettings;
import cc.baka9.catseedlogin.bukkit.event.CatSeedPlayerLoginEvent;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.bukkit.scheduling.PluginScheduler;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorState;
import cc.baka9.catseedlogin.bukkit.util.PasswordHelper;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.repository.AccountRepository;
import cc.baka9.catseedlogin.common.util.Crypt;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** 登录指令。业务状态全部交给 {@link LoginSessions} 与 {@link TwoFactorState}。 */
public final class CommandLogin implements CommandExecutor {
  private final LoginPolicySettings loginSettings;
  private final TwoFactorSettings twoFactorSettings;
  private final EmailSettings emailSettings;
  private final PlayerCache cache;
  private final LoginSessions sessions;
  private final TwoFactorState twoFactorState;
  private final AccountRepository accounts;
  private final PluginScheduler scheduler;
  private final Logger logger;

  public CommandLogin(
      LoginPolicySettings loginSettings,
      TwoFactorSettings twoFactorSettings,
      EmailSettings emailSettings,
      PlayerCache cache,
      LoginSessions sessions,
      TwoFactorState twoFactorState,
      AccountRepository accounts,
      PluginScheduler scheduler,
      Logger logger) {
    this.loginSettings = loginSettings;
    this.twoFactorSettings = twoFactorSettings;
    this.emailSettings = emailSettings;
    this.cache = cache;
    this.sessions = sessions;
    this.twoFactorState = twoFactorState;
    this.accounts = accounts;
    this.scheduler = scheduler;
    this.logger = logger;
  }

  @Override
  public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
    if (args.length == 0 || !(sender instanceof Player)) {
      return false;
    }
    Player player = (Player) sender;
    String name = player.getName();
    if (sessions.isBedrockLoginBypass(player)) {
      return true;
    }
    if (sessions.isLogin(name)) {
      sender.sendMessage(MessageKey.LOGIN_REPEAT.get());
      return true;
    }
    LoginPlayer loginPlayer = cache.getIgnoreCase(name);
    if (loginPlayer == null) {
      sender.sendMessage(MessageKey.LOGIN_NOREGISTER.get());
      return true;
    }
    if (!Crypt.match(name, args[0], loginPlayer.getPassword().trim())) {
      handleLoginFail(sender, player, loginPlayer);
      return true;
    }
    if (twoFactorSettings.isTwoFactorEnabled() && loginPlayer.isTotpEnabled()) {
      twoFactorState.setPendingLogin(loginPlayer);
      player.sendMessage(MessageKey.TWO_FACTOR_REQUIRED.get());
      return true;
    }
    sessions.completeLogin(player, loginPlayer);
    if (!Crypt.isArgon2(loginPlayer.getPassword().trim())) {
      upgradeToArgon2(loginPlayer, args[0]);
    }
    return true;
  }

  private void upgradeToArgon2(LoginPlayer loginPlayer, String rawPassword) {
    scheduler.runTaskAsync(() -> {
      try {
        LoginPlayer copy = PasswordHelper.updatePassword(loginPlayer, rawPassword);
        accounts.update(copy);
        cache.refresh(copy.getName());
      } catch (Exception e) {
        logger.warning("Failed to upgrade password hash to Argon2id for " + loginPlayer.getName());
      }
    });
  }

  private void handleLoginFail(CommandSender sender, Player player, LoginPlayer loginPlayer) {
    sender.sendMessage(MessageKey.LOGIN_FAIL.get());
    CatSeedPlayerLoginEvent event =
        new CatSeedPlayerLoginEvent(
            player, loginPlayer.getEmail(), CatSeedPlayerLoginEvent.Result.FAIL);
    Bukkit.getServer().getPluginManager().callEvent(event);
    if (emailSettings.isEmailEnabled()) {
      sender.sendMessage(MessageKey.LOGIN_FAIL_IF_FORGET.get());
    }
  }
}
