package cc.baka9.catseedlogin.bukkit.config;

/** 邮件发送相关配置的只读视图。 */
public interface EmailSettings {
  boolean isEmailEnabled();

  String getEmailAccount();

  String getEmailPassword();

  String getEmailSmtpHost();

  String getEmailSmtpPort();

  boolean isSslAuthVerify();

  String getFromPersonal();
}
