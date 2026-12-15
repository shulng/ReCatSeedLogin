package cc.baka9.catseedlogin.bukkit.application;

import cc.baka9.catseedlogin.bukkit.config.EmailSettings;
import cc.baka9.catseedlogin.bukkit.config.TwoFactorSettings;
import cc.baka9.catseedlogin.bukkit.util.PasswordHelper;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.util.Crypt;
import java.util.logging.Logger;

/** 登录用例：密码校验、两步验证分流与旧哈希升级。 */
public final class LoginApplicationService {
  private final TwoFactorSettings twoFactorSettings;
  private final EmailSettings emailSettings;
  private final Port port;
  private final Logger logger;
  private final MessageResolver messageResolver;

  public LoginApplicationService(
      TwoFactorSettings twoFactorSettings,
      EmailSettings emailSettings,
      Port port,
      Logger logger,
      MessageResolver messageResolver) {
    this.twoFactorSettings = twoFactorSettings;
    this.emailSettings = emailSettings;
    this.port = port;
    this.logger = logger;
    this.messageResolver = messageResolver;
  }

  /** 登录用例依赖的平台能力端口。 */
  public interface Port
      extends AccountCachePort.Updater,
          TaskDispatchPort,
          LoginStatePort.Completion,
          LoginStatePort.BedrockBypass {
    void setPendingTwoFactor(LoginPlayer loginPlayer);

    void publishLoginFailed(ApplicationPlayer player, String email);
  }

  public boolean login(ApplicationPlayer player, String rawPassword) {
    String name = player.getName();
    if (port.isBedrockLoginBypass(player)) {
      return true;
    }
    if (port.isLogin(name)) {
      player.sendMessage(messageResolver.resolve(MessageKey.LOGIN_REPEAT));
      return true;
    }
    LoginPlayer loginPlayer = port.findCachedAccount(name);
    if (loginPlayer == null) {
      player.sendMessage(messageResolver.resolve(MessageKey.LOGIN_NOREGISTER));
      return true;
    }
    if (!Crypt.match(name, rawPassword, loginPlayer.getPassword().trim())) {
      handleLoginFail(player, loginPlayer);
      return true;
    }
    if (twoFactorSettings.isTwoFactorEnabled() && loginPlayer.isTotpEnabled()) {
      port.setPendingTwoFactor(loginPlayer);
      player.sendMessage(messageResolver.resolve(MessageKey.TWO_FACTOR_REQUIRED));
      return true;
    }
    port.completeLogin(player, loginPlayer);
    if (!Crypt.isArgon2(loginPlayer.getPassword().trim())) {
      upgradeToArgon2(loginPlayer, rawPassword);
    }
    return true;
  }

  private void upgradeToArgon2(LoginPlayer loginPlayer, String rawPassword) {
    port.runAsync(
        () -> {
          try {
            LoginPlayer copy = PasswordHelper.updatePassword(loginPlayer, rawPassword);
            port.updateAccount(copy);
            port.refreshCache(copy.getName());
          } catch (Exception e) {
            logger.warning(
                "Failed to upgrade password hash to Argon2id for " + loginPlayer.getName());
          }
        });
  }

  private void handleLoginFail(ApplicationPlayer player, LoginPlayer loginPlayer) {
    player.sendMessage(messageResolver.resolve(MessageKey.LOGIN_FAIL));
    port.publishLoginFailed(player, loginPlayer.getEmail());
    if (emailSettings.isEmailEnabled()) {
      player.sendMessage(messageResolver.resolve(MessageKey.LOGIN_FAIL_IF_FORGET));
    }
  }
}
