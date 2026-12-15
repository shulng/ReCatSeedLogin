package cc.baka9.catseedlogin.bukkit.application;

import cc.baka9.catseedlogin.bukkit.email.EmailCode;
import cc.baka9.catseedlogin.bukkit.email.EmailCodeStore;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.util.ValidationUtil;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

/** 绑定邮箱用例：发送验证码并校验后写入账号邮箱。 */
public final class BindEmailApplicationService {
  private static final long EMAIL_CODE_DURATION = 1000 * 60 * 5;

  private final EmailCodeStore emailCodes;
  private final EmailSender emailSender;
  private final Port port;

  public BindEmailApplicationService(
      EmailCodeStore emailCodes, EmailSender emailSender, Port port) {
    this.emailCodes = emailCodes;
    this.emailSender = emailSender;
    this.port = port;
  }

  /** 绑定邮箱用例依赖的平台能力端口。 */
  public interface Port {
    boolean isBedrockLoginBypass(ApplicationPlayer player);

    LoginPlayer findCachedAccount(String name);

    boolean isLogin(String name);

    boolean isEmailEnabled();

    void updateAccount(LoginPlayer loginPlayer);

    void refreshCache(String name);

    void runAsync(Runnable task);

    void runSync(Runnable task);

    ApplicationPlayer findOnline(UUID uniqueId);
  }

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
      player.sendMessage(MessageKey.NOT_REGISTERED.get());
      return false;
    }
    if (!port.isLogin(name)) {
      player.sendMessage(MessageKey.NOT_LOGGED_IN.get());
      return false;
    }
    if (!port.isEmailEnabled()) {
      player.sendMessage(MessageKey.RESETPASSWORD_EMAIL_DISABLE.get());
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
      player.sendMessage(MessageKey.EMAIL_ALREADY_BOUND.get());
      return;
    }
    String mail = args[1];
    if (!ValidationUtil.isValidEmail(mail)) {
      player.sendMessage(MessageKey.EMAIL_FORMAT_INVALID.get());
      return;
    }
    Optional<EmailCode> existing = emailCodes.get(name, EmailCode.Type.Bind);
    if (existing.isPresent() && existing.get().getEmail().equals(mail)) {
      player.sendMessage(MessageKey.EMAIL_CODE_ALREADY_SENT.get(mail));
      return;
    }
    EmailCode bindEmail = emailCodes.create(name, mail, EMAIL_CODE_DURATION, EmailCode.Type.Bind);
    player.sendMessage(MessageKey.SENDING_EMAIL_CODE.get());
    sendEmailCode(player, name, mail, bindEmail);
  }

  private void handleVerify(ApplicationPlayer player, String name, String[] args) {
    if (args.length <= 1) {
      return;
    }
    LoginPlayer loginPlayer = port.findCachedAccount(name);
    if (loginPlayer != null
        && loginPlayer.getEmail() != null
        && ValidationUtil.isValidEmail(loginPlayer.getEmail())) {
      player.sendMessage(MessageKey.EMAIL_ALREADY_BOUND.get());
      return;
    }
    Optional<EmailCode> pending = emailCodes.get(name, EmailCode.Type.Bind);
    if (!pending.isPresent()) {
      player.sendMessage(MessageKey.NO_PENDING_EMAIL_CODE.get());
      return;
    }
    EmailCode bindEmail = pending.get();
    if (!bindEmail.getCode().equals(args[1])) {
      player.sendMessage(MessageKey.VERIFICATION_CODE_INCORRECT.get());
      return;
    }
    player.sendMessage(MessageKey.BINDING_EMAIL.get());
    port.runAsync(() -> bindEmail(player, loginPlayer, bindEmail));
  }

  private void sendEmailCode(
      ApplicationPlayer player, String name, String mail, EmailCode bindEmail) {
    port.runAsync(
        () -> {
          try {
            String content =
                MessageKey.EMAIL_BIND_EMAIL_CONTENT.get(
                    bindEmail.getCode(), name, bindEmail.getDurability() / (1000 * 60));
            emailSender.send(mail, MessageKey.EMAIL_SUBJECT_BIND_EMAIL.get(), content);
            port.runSync(
                () -> {
                  player.sendMessage(MessageKey.EMAIL_SENT_CHECK_INBOX.get(mail));
                  player.sendMessage(MessageKey.CHECK_SPAM_FOLDER.get());
                });
          } catch (Exception e) {
            port.runSync(() -> player.sendMessage(MessageKey.EMAIL_SEND_FAILED.get()));
            e.printStackTrace();
          }
        });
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
            online.sendMessage(MessageKey.EMAIL_BOUND_SUCCESS.get(bindEmail.getEmail()));
            emailCodes.remove(online.getName(), EmailCode.Type.Bind);
          });
    } catch (Exception e) {
      e.printStackTrace();
      player.sendMessage(MessageKey.INTERNAL_ERROR.get());
    }
  }
}
