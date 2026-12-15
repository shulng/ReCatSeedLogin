package cc.baka9.catseedlogin.bukkit.command;

import cc.baka9.catseedlogin.bukkit.config.EmailSettings;
import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.bukkit.email.EmailCode;
import cc.baka9.catseedlogin.bukkit.email.EmailCodeStore;
import cc.baka9.catseedlogin.bukkit.email.EmailService;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.bukkit.scheduling.PluginScheduler;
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

/** 绑定邮箱指令。验证码存储与 SMTP 发送都是注入的服务。 */
public final class CommandBindEmail implements CommandExecutor {
  private final LoginPolicySettings loginSettings;
  private final EmailSettings emailSettings;
  private final PlayerCache cache;
  private final LoginSessions sessions;
  private final EmailCodeStore emailCodes;
  private final EmailService emailService;
  private final AccountRepository accounts;
  private final PluginScheduler scheduler;

  public CommandBindEmail(
      LoginPolicySettings loginSettings,
      EmailSettings emailSettings,
      PlayerCache cache,
      LoginSessions sessions,
      EmailCodeStore emailCodes,
      EmailService emailService,
      AccountRepository accounts,
      PluginScheduler scheduler) {
    this.loginSettings = loginSettings;
    this.emailSettings = emailSettings;
    this.cache = cache;
    this.sessions = sessions;
    this.emailCodes = emailCodes;
    this.emailService = emailService;
    this.accounts = accounts;
    this.scheduler = scheduler;
  }

  @Override
  public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
    if (args.length == 0 || !(sender instanceof Player)) {
      return false;
    }
    String name = sender.getName();
    if (!canBindEmail(sender, name)) {
      return true;
    }
    String subCommand = args[0].toLowerCase(java.util.Locale.ROOT);
    if ("set".equals(subCommand)) {
      handleSet(sender, name, args);
    } else if ("verify".equals(subCommand)) {
      handleVerify(sender, name, args);
    }
    return true;
  }

  private boolean canBindEmail(CommandSender sender, String name) {
    Player player = (Player) sender;
    if (sessions.isBedrockLoginBypass(player)) {
      return false;
    }
    LoginPlayer loginPlayer = cache.getIgnoreCase(name);
    if (loginPlayer == null) {
      sender.sendMessage(MessageKey.NOT_REGISTERED.get());
      return false;
    }
    if (!sessions.isLogin(name)) {
      sender.sendMessage(MessageKey.NOT_LOGGED_IN.get());
      return false;
    }
    if (!emailSettings.isEmailEnabled()) {
      sender.sendMessage(MessageKey.RESETPASSWORD_EMAIL_DISABLE.get());
      return false;
    }
    return true;
  }

  private void handleSet(CommandSender sender, String name, String[] args) {
    if (args.length <= 1) {
      return;
    }
    LoginPlayer loginPlayer = cache.getIgnoreCase(name);
    if (loginPlayer == null) {
      return;
    }
    if (loginPlayer.getEmail() != null && ValidationUtil.isValidEmail(loginPlayer.getEmail())) {
      sender.sendMessage(MessageKey.EMAIL_ALREADY_BOUND.get());
      return;
    }
    String mail = args[1];
    if (!ValidationUtil.isValidEmail(mail)) {
      sender.sendMessage(MessageKey.EMAIL_FORMAT_INVALID.get());
      return;
    }
    Optional<EmailCode> existing = emailCodes.get(name, EmailCode.Type.Bind);
    if (existing.isPresent() && existing.get().getEmail().equals(mail)) {
      sender.sendMessage(MessageKey.EMAIL_CODE_ALREADY_SENT.get(mail));
      return;
    }
    EmailCode bindEmail = emailCodes.create(name, mail, 1000 * 60 * 5, EmailCode.Type.Bind);
    sender.sendMessage(MessageKey.SENDING_EMAIL_CODE.get());
    sendEmailCode(sender, name, mail, bindEmail);
  }

  private void handleVerify(CommandSender sender, String name, String[] args) {
    if (args.length <= 1) {
      return;
    }
    LoginPlayer loginPlayer = cache.getIgnoreCase(name);
    if (loginPlayer != null
        && loginPlayer.getEmail() != null
        && ValidationUtil.isValidEmail(loginPlayer.getEmail())) {
      sender.sendMessage(MessageKey.EMAIL_ALREADY_BOUND.get());
      return;
    }
    Optional<EmailCode> pending = emailCodes.get(name, EmailCode.Type.Bind);
    if (!pending.isPresent()) {
      sender.sendMessage(MessageKey.NO_PENDING_EMAIL_CODE.get());
      return;
    }
    EmailCode bindEmail = pending.get();
    if (!bindEmail.getCode().equals(args[1])) {
      sender.sendMessage(MessageKey.VERIFICATION_CODE_INCORRECT.get());
      return;
    }
    sender.sendMessage(MessageKey.BINDING_EMAIL.get());
    scheduler.runTaskAsync(() -> bindEmail(sender, loginPlayer, bindEmail));
  }

  private void sendEmailCode(CommandSender sender, String name, String mail, EmailCode bindEmail) {
    scheduler.runTaskAsync(() -> {
      try {
        String content =
            MessageKey.EMAIL_BIND_EMAIL_CONTENT.get(
                bindEmail.getCode(), name, bindEmail.getDurability() / (1000 * 60));
        emailService.send(mail, MessageKey.EMAIL_SUBJECT_BIND_EMAIL.get(), content);
        scheduler.runTask(() -> {
          sender.sendMessage(MessageKey.EMAIL_SENT_CHECK_INBOX.get(mail));
          sender.sendMessage(MessageKey.CHECK_SPAM_FOLDER.get());
        });
      } catch (Exception e) {
        scheduler.runTask(() -> sender.sendMessage(MessageKey.EMAIL_SEND_FAILED.get()));
        e.printStackTrace();
      }
    });
  }

  private void bindEmail(CommandSender sender, LoginPlayer loginPlayer, EmailCode bindEmail) {
    try {
      loginPlayer.setEmail(bindEmail.getEmail());
      accounts.update(loginPlayer);
      cache.refresh(loginPlayer.getName());
      scheduler.runTask(() -> {
        Player online = Bukkit.getPlayer(((Player) sender).getUniqueId());
        if (online == null || !online.isOnline()) {
          return;
        }
        online.sendMessage(MessageKey.EMAIL_BOUND_SUCCESS.get(bindEmail.getEmail()));
        emailCodes.remove(online.getName(), EmailCode.Type.Bind);
      });
    } catch (Exception e) {
      e.printStackTrace();
      sender.sendMessage(MessageKey.INTERNAL_ERROR.get());
    }
  }
}
