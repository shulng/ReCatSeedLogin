package cc.baka9.catseedlogin.bungee;

import cc.baka9.catseedlogin.bungee.config.BungeeConfigManager;
import cc.baka9.catseedlogin.common.i18n.I18n;
import cc.baka9.catseedlogin.common.proxy.LoginSessionRegistry;
import cc.baka9.catseedlogin.common.proxy.ProxyAdminCommand;
import cc.baka9.catseedlogin.common.proxy.ProxyLoginGate;
import cc.baka9.catseedlogin.common.proxy.ProxyTaskScheduler;
import java.util.concurrent.TimeUnit;
import net.md_5.bungee.api.plugin.Plugin;

public class PluginMain extends Plugin implements ProxyTaskScheduler {
  private BungeeConfigManager configManager;
  private BungeeCommunication communication;
  private BungeeProxyAdapter proxyAdapter;
  private Listeners listeners;
  private LoginSessionRegistry sessionRegistry;

  @Override
  public void onEnable() {
    configManager = new BungeeConfigManager(this);
    communication = new BungeeCommunication(configManager, getLogger());
    sessionRegistry = new LoginSessionRegistry();
    proxyAdapter = new BungeeProxyAdapter(this);
    configManager.reload();

    ProxyLoginGate loginGate =
        new ProxyLoginGate(
            sessionRegistry,
            communication,
            this,
            proxyAdapter,
            proxyAdapter,
            proxyAdapter,
            proxyAdapter);
    listeners = new Listeners(loginGate);
    ProxyAdminCommand adminCommand =
        new ProxyAdminCommand(
            "cslb",
            sessionRegistry,
            proxyAdapter,
            proxyAdapter,
            proxyAdapter,
            configManager::reload,
            proxyAdapter);

    getProxy().getPluginManager().registerListener(this, listeners);
    getProxy()
        .getPluginManager()
        .registerCommand(
            this,
            new BungeeCommands("CatSeedLoginBungee", "catseedlogin.admin", adminCommand, "cslb"));
  }

  @Override
  public void runAsync(Runnable task) {
    getProxy().getScheduler().runAsync(this, task);
  }

  @Override
  public void runDelayed(Runnable task, long delay, TimeUnit unit) {
    getProxy().getScheduler().schedule(this, task, delay, unit);
  }

  public BungeeConfigManager getConfigManager() {
    return configManager;
  }

  public I18n getI18n() {
    return configManager.getI18n();
  }

  public BungeeCommunication getCommunication() {
    return communication;
  }

  public LoginSessionRegistry getSessionRegistry() {
    return sessionRegistry;
  }
}
