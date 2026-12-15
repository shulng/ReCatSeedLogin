package cc.baka9.catseedlogin.bukkit.config;

/** 两步验证相关配置的只读视图。 */
public interface TwoFactorSettings {
  boolean isTwoFactorEnabled();

  String getTwoFactorIssuer();

  int getTwoFactorDigits();

  int getTwoFactorPeriod();

  int getTwoFactorRecoveryCodeCount();

  int getTwoFactorMaxAttempts();

  int getTwoFactorAttemptWindow();

  int getTwoFactorPendingTimeout();
}
