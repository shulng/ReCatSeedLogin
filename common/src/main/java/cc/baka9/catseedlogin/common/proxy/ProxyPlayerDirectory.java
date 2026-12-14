package cc.baka9.catseedlogin.common.proxy;

/** 代理端在线玩家目录抽象，屏蔽 Bungee/Velocity 的玩家 API。 */
public interface ProxyPlayerDirectory {

  /** 玩家当前是否在线。 */
  boolean isOnline(String playerName);

  /** 向玩家发送一条已经过 I18n 处理的文本。 */
  void sendMessage(String playerName, String message);

  /** 将玩家踢出代理服务器。 */
  void kick(String playerName, String reason);
}
