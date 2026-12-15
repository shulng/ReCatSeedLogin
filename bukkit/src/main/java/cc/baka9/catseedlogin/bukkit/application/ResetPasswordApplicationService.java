package cc.baka9.catseedlogin.bukkit.application;

import cc.baka9.catseedlogin.bukkit.email.EmailCode;
import cc.baka9.catseedlogin.bukkit.email.EmailCodeStore;
import cc.baka9.catseedlogin.bukkit.util.PasswordHelper;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.util.ValidationUtil;
import java.util.Optional;

/** 邮箱重置密码用例：发送重置验证码并用验证码改密。 */
public final class ResetPasswordApplicationService {
  private static final long EMAIL_CODE_DURATION = 1000 * 60 * 5;

  private final EmailCodeStore emailCodes;
  private final EmailSender emailSender;
  private final Port port;

  public ResetPasswordApplicationService(
      EmailCodeStore emailCodes, EmailSender emailSender, Port port) {
    this.emailCodes = emailCodes;
    this.emailSender = emailSender;
    this.port = port;
  }

  /** 邮箱重置密码用例依赖的平台能力端口。 */
  public interface Port {
    boolean isBedrockLoginBypass(ApplicationPlayer player);

    LoginPlayer findCachedAccount(String name);

    boolean isEmailEnabled();

    void updateAccount(LoginPlayer loginPlayer);

    void refreshCache(String name);

    void removeLogin(LoginPlayer loginPlayer);

    void runAsync(Runnable task);

    void runSync(Runnable task);

    ApplicationPlayer findOnline(String name);

    boolean isCanTpSpawnLocation();

    void teleportToSpawn(ApplicationPlayer player);

    boolean isProtocolAvailable();

    void sendBlankInventory(ApplicationPlayer player);
  }

  public boolean handle(ApplicationPlayer player, String[] args) {
    if (args.length == 0) {
      return false;
    }
    String name = player.getName();
    if (port.isBedrockLoginBypass(player)) {
      return true;
    }
    LoginPlayer loginPlayer = port.findCachedAccount(name);
    if (loginPlayer == null) {
      player.sendMessage(MessageKey.RESETPASSWORD_NOREGISTER.get());
      return true;
    }
    if (!port.isEmailEnabled()) {
      player.sendMessage(MessageKey.RESETPASSWORD_EMAIL_DISABLE.get());
      return true;
    }
    if (args[0].equalsIgnoreCase("forget")) {
      return handleForget(player, name, loginPlayer);
    }
    if (args[0].equalsIgnoreCase("re") && args.length > 2) {
      return handleReset(player, loginPlayer, args[1], args[2]);
    }
    return true;
  }

  private boolean handleForget(ApplicationPlayer player, String name, LoginPlayer loginPlayer) {
    if (loginPlayer.getEmail() == null) {
      player.sendMessage(MessageKey.RESETPASSWORD_EMAIL_NO_SET.get());
      return true;
    }
    Optional<EmailCode> existing = emailCodes.get(name, EmailCode.Type.ResetPassword);
    if (existing.isPresent()) {
      player.sendMessage(
          MessageKey.RESETPASSWORD_EMAIL_REPEAT_SEND_MESSAGE
              .get()
              .replace("{email}", existing.get().getEmail()));
      return true;
    }
    EmailCode emailCode =
        emailCodes.create(
            name, loginPlayer.getEmail(), EMAIL_CODE_DURATION, EmailCode.Type.ResetPassword);
    player.sendMessage(
        MessageKey.RESETPASSWORD_EMAIL_SENDING_MESSAGE
            .get()
            .replace("{email}", loginPlayer.getEmail()));
    port.runAsync(
        () -> {
          try {
            String content =
                MessageKey.EMAIL_RESET_PASSWORD_CONTENT.get(
                    emailCode.getCode(), name, emailCode.getDurability() / (1000 * 60));
            emailSender.send(
                emailCode.getEmail(), MessageKey.EMAIL_SUBJECT_RESET_PASSWORD.get(), content);
            port.runSync(
                () ->
                    player.sendMessage(
                        MessageKey.RESETPASSWORD_EMAIL_SENT_MESSAGE
                            .get()
                            .replace("{email}", emailCode.getEmail())));
          } catch (Exception e) {
            port.runSync(() -> player.sendMessage(MessageKey.RESETPASSWORD_EMAIL_WARN.get()));
            e.printStackTrace();
          }
        });
    return true;
  }

  private boolean handleReset(
      ApplicationPlayer player, LoginPlayer loginPlayer, String code, String password) {
    if (loginPlayer.getEmail() == null) {
      player.sendMessage(MessageKey.RESETPASSWORD_EMAIL_NO_SET.get());
      return true;
    }
    Optional<EmailCode> pending =
        emailCodes.get(loginPlayer.getName(), EmailCode.Type.ResetPassword);
    if (!pending.isPresent()) {
      player.sendMessage(MessageKey.RESETPASSWORD_FAIL.get());
      return true;
    }
    if (!pending.get().getCode().equals(code)) {
      player.sendMessage(MessageKey.RESETPASSWORD_EMAILCODE_INCORRECT.get());
      return true;
    }
    if (ValidationUtil.isPasswordTooSimple(password)) {
      player.sendMessage(MessageKey.COMMON_PASSWORD_SO_SIMPLE.get());
      return true;
    }
    player.sendMessage(MessageKey.RESETTING_PASSWORD.get());
    String name = loginPlayer.getName();
    port.runAsync(() -> executePasswordReset(name, loginPlayer, password, player));
    return true;
  }

  private void executePasswordReset(
      String name, LoginPlayer loginPlayer, String password, ApplicationPlayer player) {
    try {
      LoginPlayer copy = PasswordHelper.updatePassword(loginPlayer, password);
      port.updateAccount(copy);
      port.refreshCache(name);
      port.removeLogin(loginPlayer);
      emailCodes.remove(name, EmailCode.Type.ResetPassword);
      port.runSync(() -> notifyResetSuccess(name));
    } catch (Exception e) {
      player.sendMessage(MessageKey.DATABASE_ERROR.get());
      e.printStackTrace();
    }
  }

  private void notifyResetSuccess(String name) {
    ApplicationPlayer online = port.findOnline(name);
    if (online == null || !online.isOnline()) {
      return;
    }
    if (port.isCanTpSpawnLocation()) {
      port.teleportToSpawn(online);
    }
    online.sendMessage(MessageKey.RESETPASSWORD_SUCCESS.get());
    if (port.isProtocolAvailable()) {
      port.sendBlankInventory(online);
    }
  }
}
