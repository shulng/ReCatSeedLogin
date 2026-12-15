package cc.baka9.catseedlogin.common.proxy;

/** 以玩家身份执行命令的抽象，命令文本不含前导 "/"。 */
public interface ProxyCommandDispatcher {

  /** 在玩家对应的服务器上执行命令。 */
  void dispatch(String playerName, String command);
}
