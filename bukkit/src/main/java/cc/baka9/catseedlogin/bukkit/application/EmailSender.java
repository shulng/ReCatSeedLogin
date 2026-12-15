package cc.baka9.catseedlogin.bukkit.application;

/** 邮件发送端口，隔离 SMTP 实现并便于应用服务测试。 */
@FunctionalInterface
public interface EmailSender {
  void send(String recipient, String subject, String content);
}
