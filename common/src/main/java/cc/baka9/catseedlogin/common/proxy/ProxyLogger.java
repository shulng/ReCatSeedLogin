package cc.baka9.catseedlogin.common.proxy;

/** 代理端日志抽象，避免共享核心直接依赖具体日志框架。 */
public interface ProxyLogger {

  void error(String message, Throwable error);

  void warn(String message);
}
