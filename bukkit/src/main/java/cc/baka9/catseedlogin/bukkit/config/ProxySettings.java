package cc.baka9.catseedlogin.bukkit.config;

/** 代理通信相关配置的只读视图。 */
public interface ProxySettings {
  boolean isProxyEnabled();

  String getProxyHost();

  int getProxyPort();

  String getProxyAuthKey();
}
