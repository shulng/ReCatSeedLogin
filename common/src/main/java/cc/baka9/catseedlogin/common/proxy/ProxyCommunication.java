package cc.baka9.catseedlogin.common.proxy;

/** 登录门禁访问后端服登录状态所需的最小通信端口。 */
public interface ProxyCommunication {

  /** 向后端服确认玩家是否已登录：1 表示已登录，0 表示未登录。 */
  int sendConnectRequest(String playerName);

  /** 向玩家当前登录的后端服补发 keep-alive。 */
  void sendKeepLoggedInRequest(String playerName);
}
