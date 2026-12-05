package cc.baka9.catseedlogin.bungee;

import cc.baka9.catseedlogin.bungee.config.BungeeConfigManager;
import cc.baka9.catseedlogin.common.i18n.I18n;
import net.md_5.bungee.api.plugin.Plugin;
import net.md_5.bungee.api.scheduler.ScheduledTask;

public class PluginMain extends Plugin {
  public static PluginMain instance;
  private BungeeConfigManager configManager;
  private BungeeCommunication communication;

  @Override
  public void onEnable() {
    instance = this;
    configManager = new BungeeConfigManager(this);
    communication = new BungeeCommunication(configManager, getLogger());
    configManager.reload();
    getProxy()
        .getPluginManager()
        .registerListener(this, new Listeners(configManager, communication));
    getProxy()
        .getPluginManager()
        .registerCommand(
            this,
            new BungeeCommands("CatSeedLoginBungee", "catseedlogin.admin", configManager, "cslb"));
  }

  public static ScheduledTask runAsync(Runnable runnable) {
    return instance.getProxy().getScheduler().runAsync(instance, runnable);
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
}
