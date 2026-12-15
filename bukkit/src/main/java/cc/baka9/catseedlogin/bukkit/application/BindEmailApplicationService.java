package cc.baka9.catseedlogin.bukkit.application;

import cc.baka9.catseedlogin.bukkit.email.EmailCode;
import cc.baka9.catseedlogin.bukkit.email.EmailCodeStore;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.util.ValidationUtil;
import java.util.Locale;
import java.util.Optional;

/** 绑定邮箱用例：发送验证码并校验后写入账号邮箱。 */
public final class BindEmailApplicationService {
  private final EmailCodeStore emailCodes;
  private final EmailCodeDelivery emailCodeDelivery;
  private final Port port;
  private final MessageResolver messageResolver;

  public BindEmailApplicationService(
      EmailCodeStore emailCodes,
      EmailCodeDelivery emailCodeDelivery,
      Port port,
      MessageResolver messageResolver) {
    this.emailCodes = emailCodes;
    this.emailCodeDelivery = emailCodeDelivery;
    this.port = port;
    this.messageResolver = messageResolver;
  }

  /** 绑定邮箱用例依赖的平台能力端口。 */
  public interface Port
      extends AccountCachePort.Updater,
          TaskDispatchPort.Sync,
          LoginStatePort.BedrockBypass,
          LoginStatePort,
          LoginStatePort.EmailGate,
          OnlinePlayerPort.ByUniqueId {}

  public boolean handle(ApplicationPlayer player, String[] args) {
    if (args.length == 0) {
      return false;
    }
    String name = player.getName();
    if (!canBindEmail(player, name)) {
      return true;
    }
    String subCommand = args[0].toLowerCase(Locale.ROOT);
    if ("set".equals(subCommand)) {
      handleSet(player, name, args);
    } else if ("verify".equals(subCommand)) {
      handleVerify(player, name, args);
    }
    return true;
  }

  private boolean canBindEmail(ApplicationPlayer player, String name) {
    if (port.isBedrockLoginBypass(player)) {
      return false;
    }
    LoginPlayer loginPlayer = port.findCachedAccount(name);
    if (loginPlayer == null) {
      player.sendMessage(messageResolver.resolve(MessageKey.NOT_REGISTERED));
      return false;
    }
    if (!port.isLogin(name)) {
      player.sendMessage(messageResolver.resolve(MessageKey.NOT_LOGGED_IN));
      return false;
    }
    if (!port.isEmailEnabled()) {
      player.sendMessage(messageResolver.resolve(MessageKey.RESETPASSWORD_EMAIL_DISABLE));
      return false;
    }
    return true;
  }

  private void handleSet(ApplicationPlayer player, String name, String[] args) {
    if (args.length <= 1) {
      return;
    }
    LoginPlayer loginPlayer = port.findCachedAccount(name);
    if (loginPlayer == null) {
      return;
    }
    if (loginPlayer.getEmail() != null && ValidationUtil.isValidEmail(loginPlayer.getEmail())) {
      player.sendMessage(messageResolver.resolve(MessageKey.EMAIL_ALREADY_BOUND));
      return;
    }
    String mail = args[1];
    if (!ValidationUtil.isValidEmail(mail)) {
      player.sendMessage(messageResolver.resolve(MessageKey.EMAIL_FORMAT_INVALID));
      return;
    }
    Optional<EmailCode> existing = emailCodes.get(name, EmailCode.Type.Bind);
    if (existing.isPresent() && existing.get().getEmail().equals(mail)) {
      player.sendMessage(messageResolver.resolve(MessageKey.EMAIL_CODE_ALREADY_SENT, mail));
      return;
    }
    EmailCode bindEmail =
        emailCodes.create(name, mail, EmailCodeDelivery.EMAIL_CODE_DURATION, EmailCode.Type.Bind);
    player.sendMessage(messageResolver.resolve(MessageKey.SENDING_EMAIL_CODE));
    emailCodeDelivery.deliver(
        bindEmail,
        name,
        MessageKey.EMAIL_SUBJECT_BIND_EMAIL,
        MessageKey.EMAIL_BIND_EMAIL_CONTENT,
        () -> {
          player.sendMessage(messageResolver.resolve(MessageKey.EMAIL_SENT_CHECK_INBOX, mail));
          player.sendMessage(messageResolver.resolve(MessageKey.CHECK_SPAM_FOLDER));
        },
        () -> player.sendMessage(messageResolver.resolve(MessageKey.EMAIL_SEND_FAILED)));
  }

  private void handleVerify(ApplicationPlayer player, String name, String[] args) {
    if (args.length <= 1) {
      return;
    }
    LoginPlayer loginPlayer = port.findCachedAccount(name);
    if (loginPlayer != null
        && loginPlayer.getEmail() != null
        && ValidationUtil.isValidEmail(loginPlayer.getEmail())) {
      player.sendMessage(messageResolver.resolve(MessageKey.EMAIL_ALREADY_BOUND));
      return;
    }
    Optional<EmailCode> pending = emailCodes.get(name, EmailCode.Type.Bind);
    if (!pending.isPresent()) {
      player.sendMessage(messageResolver.resolve(MessageKey.NO_PENDING_EMAIL_CODE));
      return;
    }
    EmailCode bindEmail = pending.get();
    if (!bindEmail.getCode().equals(args[1])) {
      player.sendMessage(messageResolver.resolve(MessageKey.VERIFICATION_CODE_INCORRECT));
      return;
    }
    player.sendMessage(messageResolver.resolve(MessageKey.BINDING_EMAIL));
    port.runAsync(() -> bindEmail(player, loginPlayer, bindEmail));
  }

  private void bindEmail(ApplicationPlayer player, LoginPlayer loginPlayer, EmailCode bindEmail) {
    try {
      loginPlayer.setEmail(bindEmail.getEmail());
      port.updateAccount(loginPlayer);
      port.refreshCache(loginPlayer.getName());
      port.runSync(
          () -> {
            ApplicationPlayer online = port.findOnline(player.getUniqueId());
            if (online == null || !online.isOnline()) {
              return;
            }
            online.sendMessage(
                messageResolver.resolve(MessageKey.EMAIL_BOUND_SUCCESS, bindEmail.getEmail()));
            emailCodes.remove(online.getName(), EmailCode.Type.Bind);
          });
    } catch (Exception e) {
      e.printStackTrace();
      player.sendMessage(messageResolver.resolve(MessageKey.INTERNAL_ERROR));
    }
  }
}
