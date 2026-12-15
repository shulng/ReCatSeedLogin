package cc.baka9.catseedlogin.common.proxy;

/** 登录门禁和管理命令使用的代理平台能力。 */
public interface ProxyPlatform extends ProxyPlayerDirectory, ProxyCommandDispatcher, ProxyLogger {

  /** 玩家进入登录服务器后补发 keep-alive 的延迟毫秒数，0 表示立即提交异步任务。 */
  long getKeepAliveDelayMillis();

  /** 直接进入登录服务器时，是否异步向后端确认会话。 */
  default boolean refreshSessionOnLoginServerConnect() {
    return false;
  }

  /** 服务器是否已在代理端注册。 */
  boolean isServerOnline(String serverName);
}
