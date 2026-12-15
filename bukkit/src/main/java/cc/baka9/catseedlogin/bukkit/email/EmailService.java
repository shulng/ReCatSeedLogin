package cc.baka9.catseedlogin.bukkit.email;

import cc.baka9.catseedlogin.bukkit.config.EmailSettings;
import org.apache.commons.mail.DefaultAuthenticator;
import org.apache.commons.mail.EmailException;
import org.apache.commons.mail.HtmlEmail;

/** SMTP 邮件发送。配置来自 {@link EmailSettings}，便于测试与重载。 */
public final class EmailService {
  private final EmailSettings settings;

  public EmailService(EmailSettings settings) {
    this.settings = settings;
  }

  public void send(String recipient, String subject, String content) {
    if (recipient == null || recipient.isEmpty() || !settings.isEmailEnabled()) return;
    HtmlEmail email = new HtmlEmail();
    email.setHostName(settings.getEmailSmtpHost());
    try {
      email.setSmtpPort(Integer.parseInt(settings.getEmailSmtpPort()));
    } catch (NumberFormatException e) {
      return;
    }
    email.setAuthenticator(
        new DefaultAuthenticator(settings.getEmailAccount(), settings.getEmailPassword()));
    if (settings.isSslAuthVerify()) {
      email.setSSLOnConnect(true);
      email.setSSLCheckServerIdentity(true);
    } else {
      email.setStartTLSEnabled(true);
    }
    try {
      email.setFrom(settings.getEmailAccount(), settings.getFromPersonal());
      email.setSubject(subject);
      email.setHtmlMsg(content);
      email.addTo(recipient);
      email.setCharset("UTF-8");
      email.send();
    } catch (EmailException e) {
      e.printStackTrace();
    }
  }
}
