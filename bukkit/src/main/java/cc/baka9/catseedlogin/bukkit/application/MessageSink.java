package cc.baka9.catseedlogin.bukkit.application;

/** 管理命令的纯文本消息出口。 */
@FunctionalInterface
public interface MessageSink {
  void sendMessage(String message);
}
