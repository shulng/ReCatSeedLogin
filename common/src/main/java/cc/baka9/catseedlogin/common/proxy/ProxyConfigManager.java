package cc.baka9.catseedlogin.common.proxy;

import cc.baka9.catseedlogin.common.config.BaseConfigManager;
import cc.baka9.catseedlogin.common.config.ConfigKey;
import cc.baka9.catseedlogin.common.config.ConfigKeys;
import java.io.File;
import java.io.InputStream;
import java.util.Objects;
import java.util.function.Function;

/** 两种代理共用的配置加载入口，完整构造快照后才向事件线程发布。 */
public final class ProxyConfigManager extends BaseConfigManager {

  private final Function<String, InputStream> resources;
  private volatile ProxyConfiguration snapshot;

  public ProxyConfigManager(File dataFolder, Function<String, InputStream> resources) {
    this.resources = Objects.requireNonNull(resources, "resources");
    initConfig(dataFolder, "config.yml");
    snapshot = readSnapshot();
  }

  @Override
  public InputStream getResource(String name) {
    return resources.apply(name);
  }

  public ProxyConfiguration snapshot() {
    return snapshot;
  }

  @Override
  public synchronized void reload() {
    super.reload();
    snapshot = readSnapshot();
  }

  @Override
  public synchronized <T> void set(ConfigKey<T> key, T value) {
    super.set(key, value);
  }

  @Override
  public synchronized <T> void setRaw(ConfigKey<T> key, T value) {
    super.setRaw(key, value);
    snapshot = readSnapshot();
  }

  private ProxyConfiguration readSnapshot() {
    return new ProxyConfiguration(
        get(ConfigKeys.PROXY_HOST),
        get(ConfigKeys.PROXY_PORT),
        get(ConfigKeys.PROXY_AUTH_KEY),
        get(ConfigKeys.PROXY_LOGIN_SERVER_NAME),
        get(ConfigKeys.BEFORE_LOGIN_COMMAND_WHITELIST));
  }
}
