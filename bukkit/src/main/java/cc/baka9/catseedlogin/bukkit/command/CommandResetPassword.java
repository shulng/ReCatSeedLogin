package cc.baka9.catseedlogin.bukkit.command;

import cc.baka9.catseedlogin.bukkit.config.EmailSettings;
import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.bukkit.email.EmailCode;
import cc.baka9.catseedlogin.bukkit.email.EmailCodeStore;
import cc.baka9.catseedlogin.bukkit.email.EmailService;
import cc.baka9.catseedlogin.bukkit.location.LocationService;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.bukkit.protocol.ProtocolBridge;
import cc.baka9.catseedlogin.bukkit.scheduling.PluginScheduler;
import cc.baka9.catseedlogin.bukkit.util.PasswordHelper;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.repository.AccountRepository;
import cc.baka9.catseedlogin.common.util.ValidationUtil;
import java.util.Optional;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** 邮箱重置密码指令。 */
public final class CommandResetPassword implements CommandExecutor {
  private static final long EMAIL_CODE_DURATION = 1000 * 60 * 5;

  private final LoginPolicySettings loginSettings;
  private final EmailSettings emailSettings;
  private final PlayerCache cache;
  private final LoginSessions sessions;
  private final EmailCodeStore emailCodes;
  private final EmailService emailService;
  private final AccountRepository accounts;
  private final LocationService locations;
  private final ProtocolBridge protocol;
  private final PluginScheduler scheduler;

  public CommandResetPassword(
      LoginPolicySettings loginSettings,
      EmailSettings emailSettings,
      PlayerCache cache,
      LoginSessions sessions,
      EmailCodeStore emailCodes,
      EmailService emailService,
      AccountRepository accounts,
      LocationService locations,
      ProtocolBridge protocol,
      PluginScheduler scheduler) {
    this.loginSettings = loginSettings;
    this.emailSettings = emailSettings;
    this.cache = cache;
    this.sessions = sessions;
    this.emailCodes = emailCodes;
    this.emailService = emailService;
    this.accounts = accounts;
    this.locations = locations;
    this.protocol = protocol;
    this.scheduler = scheduler;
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
    LoginPlayer loginPlayer = cache.getIgnoreCase(name);
    if (loginPlayer == null) {
      sender.sendMessage(MessageKey.RESETPASSWORD_NOREGISTER.get());
      return true;
    }
    if (!emailSettings.isEmailEnabled()) {
      sender.sendMessage(MessageKey.RESETPASSWORD_EMAIL_DISABLE.get());
      return true;
    }
    if (args[0].equalsIgnoreCase("forget")) {
      return handleForget(sender, name, loginPlayer);
    }
    if (args[0].equalsIgnoreCase("re") && args.length > 2) {
      return handleReset(player, loginPlayer, args[1], args[2]);
    }
    return true;
  }

  private boolean handleForget(CommandSender sender, String name, LoginPlayer loginPlayer) {
    if (loginPlayer.getEmail() == null) {
      sender.sendMessage(MessageKey.RESETPASSWORD_EMAIL_NO_SET.get());
      return true;
    }
    Optional<EmailCode> existing = emailCodes.get(name, EmailCode.Type.ResetPassword);
    if (existing.isPresent()) {
      sender.sendMessage(
          MessageKey.RESETPASSWORD_EMAIL_REPEAT_SEND_MESSAGE
              .get()
              .replace("{email}", existing.get().getEmail()));
      return true;
    }
    EmailCode emailCode =
        emailCodes.create(
            name, loginPlayer.getEmail(), EMAIL_CODE_DURATION, EmailCode.Type.ResetPassword);
    sender.sendMessage(
        MessageKey.RESETPASSWORD_EMAIL_SENDING_MESSAGE
            .get()
            .replace("{email}", loginPlayer.getEmail()));
    scheduler.runTaskAsync(() -> {
      try {
        String content =
            MessageKey.EMAIL_RESET_PASSWORD_CONTENT.get(
                emailCode.getCode(), name, emailCode.getDurability() / (1000 * 60));
        emailService.send(
            emailCode.getEmail(), MessageKey.EMAIL_SUBJECT_RESET_PASSWORD.get(), content);
        scheduler.runTask(() ->
            sender.sendMessage(
                MessageKey.RESETPASSWORD_EMAIL_SENT_MESSAGE
                    .get()
                    .replace("{email}", emailCode.getEmail())));
      } catch (Exception e) {
        scheduler.runTask(() -> sender.sendMessage(MessageKey.RESETPASSWORD_EMAIL_WARN.get()));
        e.printStackTrace();
      }
    });
    return true;
  }

  private boolean handleReset(
      Player player, LoginPlayer loginPlayer, String code, String password) {
    CommandSender sender = player;
    if (loginPlayer.getEmail() == null) {
      sender.sendMessage(MessageKey.RESETPASSWORD_EMAIL_NO_SET.get());
      return true;
    }
    Optional<EmailCode> pending =
        emailCodes.get(loginPlayer.getName(), EmailCode.Type.ResetPassword);
    if (!pending.isPresent()) {
      sender.sendMessage(MessageKey.RESETPASSWORD_FAIL.get());
      return true;
    }
    if (!pending.get().getCode().equals(code)) {
      sender.sendMessage(MessageKey.RESETPASSWORD_EMAILCODE_INCORRECT.get());
      return true;
    }
    if (ValidationUtil.isPasswordTooSimple(password)) {
      sender.sendMessage(MessageKey.COMMON_PASSWORD_SO_SIMPLE.get());
      return true;
    }
    sender.sendMessage(MessageKey.RESETTING_PASSWORD.get());
    String name = loginPlayer.getName();
    scheduler.runTaskAsync(() -> executePasswordReset(name, loginPlayer, password, sender));
    return true;
  }

  private void executePasswordReset(
      String name, LoginPlayer loginPlayer, String password, CommandSender sender) {
    try {
      LoginPlayer copy = PasswordHelper.updatePassword(loginPlayer, password);
      accounts.update(copy);
      cache.refresh(name);
      sessions.remove(loginPlayer);
      emailCodes.remove(name, EmailCode.Type.ResetPassword);
      scheduler.runTask(() -> notifyResetSuccess(name));
    } catch (Exception e) {
      sender.sendMessage(MessageKey.DATABASE_ERROR.get());
      e.printStackTrace();
    }
  }

  private void notifyResetSuccess(String name) {
    Player player = Bukkit.getPlayer(name);
    if (player == null || !player.isOnline()) {
      return;
    }
    if (loginSettings.isCanTpSpawnLocation()) {
      scheduler.teleport(player, locations.spawnLocation());
    }
    player.sendMessage(MessageKey.RESETPASSWORD_SUCCESS.get());
    if (protocol.isAvailable()) {
      protocol.sendBlankInventory(player);
    }
  }
}
