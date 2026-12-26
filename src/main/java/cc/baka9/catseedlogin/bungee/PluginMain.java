package cc.baka9.catseedlogin.bungee;

import cc.baka9.catseedlogin.bungee.config.BungeeConfigManager;
import cc.baka9.catseedlogin.common.i18n.I18n;
import cc.baka9.catseedlogin.common.proxy.LoginSessionRegistry;
import cc.baka9.catseedlogin.common.proxy.ProxyTaskScheduler;
import java.util.concurrent.TimeUnit;
import net.md_5.bungee.api.plugin.Plugin;

public class PluginMain extends Plugin implements ProxyTaskScheduler {
  private BungeeConfigManager configManager;
  private BungeeCommunication communication;
  private Listeners listeners;
  private LoginSessionRegistry sessionRegistry;

  @Override
  public void onEnable() {
    configManager = new BungeeConfigManager(this);
    communication = new BungeeCommunication(configManager, getLogger());
    sessionRegistry = new LoginSessionRegistry();
    listeners = new Listeners(configManager, communication, sessionRegistry, this);
    configManager.reload();
    getProxy().getPluginManager().registerListener(this, listeners);
    getProxy()
        .getPluginManager()
        .registerCommand(
            this,
            new BungeeCommands("CatSeedLoginBungee", "catseedlogin.admin", configManager, "cslb"));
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
