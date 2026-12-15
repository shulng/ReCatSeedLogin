package cc.baka9.catseedlogin.bukkit.application;

import cc.baka9.catseedlogin.bukkit.email.EmailCode;
import cc.baka9.catseedlogin.bukkit.email.EmailCodeStore;
import cc.baka9.catseedlogin.bukkit.util.PasswordHelper;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.util.ValidationUtil;
import java.util.Optional;

/** 邮箱重置密码用例：发送重置验证码并用验证码改密。 */
public final class ResetPasswordApplicationService {
  private final EmailCodeStore emailCodes;
  private final EmailCodeDelivery emailCodeDelivery;
  private final Port port;
  private final MessageResolver messageResolver;

  public ResetPasswordApplicationService(
      EmailCodeStore emailCodes,
      EmailCodeDelivery emailCodeDelivery,
      Port port,
      MessageResolver messageResolver) {
    this.emailCodes = emailCodes;
    this.emailCodeDelivery = emailCodeDelivery;
    this.port = port;
    this.messageResolver = messageResolver;
  }

  /** 邮箱重置密码用例依赖的平台能力端口。 */
  public interface Port
      extends AccountCachePort.Updater,
          TaskDispatchPort.Sync,
          PostLoginEffectPort,
          LoginStatePort.BedrockBypass,
          LoginStatePort.EmailGate,
          OnlinePlayerPort {}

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
      player.sendMessage(messageResolver.resolve(MessageKey.RESETPASSWORD_NOREGISTER));
      return true;
    }
    if (!port.isEmailEnabled()) {
      player.sendMessage(messageResolver.resolve(MessageKey.RESETPASSWORD_EMAIL_DISABLE));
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
      player.sendMessage(messageResolver.resolve(MessageKey.RESETPASSWORD_EMAIL_NO_SET));
      return true;
    }
    Optional<EmailCode> existing = emailCodes.get(name, EmailCode.Type.ResetPassword);
    if (existing.isPresent()) {
      player.sendMessage(
          messageResolver
              .resolve(MessageKey.RESETPASSWORD_EMAIL_REPEAT_SEND_MESSAGE)
              .replace("{email}", existing.get().getEmail()));
      return true;
    }
    EmailCode emailCode =
        emailCodes.create(
            name,
            loginPlayer.getEmail(),
            EmailCodeDelivery.EMAIL_CODE_DURATION,
            EmailCode.Type.ResetPassword);
    player.sendMessage(
        messageResolver
            .resolve(MessageKey.RESETPASSWORD_EMAIL_SENDING_MESSAGE)
            .replace("{email}", loginPlayer.getEmail()));
    emailCodeDelivery.deliver(
        emailCode,
        name,
        MessageKey.EMAIL_SUBJECT_RESET_PASSWORD,
        MessageKey.EMAIL_RESET_PASSWORD_CONTENT,
        () ->
            player.sendMessage(
                messageResolver
                    .resolve(MessageKey.RESETPASSWORD_EMAIL_SENT_MESSAGE)
                    .replace("{email}", emailCode.getEmail())),
        () -> player.sendMessage(messageResolver.resolve(MessageKey.RESETPASSWORD_EMAIL_WARN)));
    return true;
  }

  private boolean handleReset(
      ApplicationPlayer player, LoginPlayer loginPlayer, String code, String password) {
    if (loginPlayer.getEmail() == null) {
      player.sendMessage(messageResolver.resolve(MessageKey.RESETPASSWORD_EMAIL_NO_SET));
      return true;
    }
    Optional<EmailCode> pending =
        emailCodes.get(loginPlayer.getName(), EmailCode.Type.ResetPassword);
    if (!pending.isPresent()) {
      player.sendMessage(messageResolver.resolve(MessageKey.RESETPASSWORD_FAIL));
      return true;
    }
    if (!pending.get().getCode().equals(code)) {
      player.sendMessage(messageResolver.resolve(MessageKey.RESETPASSWORD_EMAILCODE_INCORRECT));
      return true;
    }
    if (ValidationUtil.isPasswordTooSimple(password)) {
      player.sendMessage(messageResolver.resolve(MessageKey.COMMON_PASSWORD_SO_SIMPLE));
      return true;
    }
    player.sendMessage(messageResolver.resolve(MessageKey.RESETTING_PASSWORD));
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
      player.sendMessage(messageResolver.resolve(MessageKey.DATABASE_ERROR));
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
    online.sendMessage(messageResolver.resolve(MessageKey.RESETPASSWORD_SUCCESS));
    if (port.isProtocolAvailable()) {
      port.sendBlankInventory(online);
    }
  }
}
