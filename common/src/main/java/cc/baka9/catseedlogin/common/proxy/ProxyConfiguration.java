package cc.baka9.catseedlogin.common.proxy;

import cc.baka9.catseedlogin.common.config.ConfigConstants;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/** 一次加载得到的代理配置，供门禁、状态命令与后端客户端共享。 */
public final class ProxyConfiguration {

  private final String host;
  private final int port;
  private final String authKey;
  private final String loginServerName;
  private final List<Pattern> commandWhiteList;

  public ProxyConfiguration(
      String host, int port, String authKey, String loginServerName, List<String> commandPatterns) {
    this.host = Objects.requireNonNull(host, "host");
    this.port = port;
    this.authKey = Objects.requireNonNull(authKey, "authKey");
    this.loginServerName = Objects.requireNonNull(loginServerName, "loginServerName");
    this.commandWhiteList =
        Collections.unmodifiableList(ConfigConstants.compilePatterns(commandPatterns));
  }

  public String getHost() {
    return host;
  }

  public int getPort() {
    return port;
  }

  public String getAuthKey() {
    return authKey;
  }

  public String getLoginServerName() {
    return loginServerName;
  }

  public List<Pattern> getCommandWhiteList() {
    return commandWhiteList;
  }

  public String getProxyAddress() {
    return host + ":" + port;
  }
}
