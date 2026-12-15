package cc.baka9.catseedlogin.common.proxy;

/** 代理平台端口聚合：一次注入提供登录门禁与管理命令所需的全部平台能力。 */
public interface ProxyPlatform
    extends ProxySettings, ProxyPlayerDirectory, ProxyCommandDispatcher, ProxyLogger {

  /** 代理端与后端通信使用的地址，形如 host:port。 */
  String getProxyAddress();

  /** 登录服务器是否已在代理端注册。 */
  boolean isLoginServerOnline();
}
