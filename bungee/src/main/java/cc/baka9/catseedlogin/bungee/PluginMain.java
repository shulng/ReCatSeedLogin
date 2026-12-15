package cc.baka9.catseedlogin.bungee;

import cc.baka9.catseedlogin.common.communication.SocketProxyCommunication;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import cc.baka9.catseedlogin.common.proxy.LoginSessionRegistry;
import cc.baka9.catseedlogin.common.proxy.ProxyAdminCommand;
import cc.baka9.catseedlogin.common.proxy.ProxyConfigManager;
import cc.baka9.catseedlogin.common.proxy.ProxyConfiguration;
import cc.baka9.catseedlogin.common.proxy.ProxyLoginGate;
import cc.baka9.catseedlogin.common.proxy.ProxyTaskScheduler;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import net.md_5.bungee.api.plugin.Plugin;

public class PluginMain extends Plugin implements ProxyTaskScheduler {

  private static final String COMMAND_ALIAS = "cslb";

  @Override
  public void onEnable() {
    ProxyConfigManager configManager =
        new ProxyConfigManager(getDataFolder(), this::getResourceAsStream);
    configManager.reload();

    Supplier<ProxyConfiguration> configuration = configManager::snapshot;
    MessageResolver messageResolver = configManager.getI18n();
    LoginSessionRegistry sessions = new LoginSessionRegistry();
    BungeeProxyAdapter platform = new BungeeProxyAdapter(getProxy(), getLogger());
    SocketProxyCommunication communication =
        new SocketProxyCommunication(configuration, platform, messageResolver);
    ProxyLoginGate loginGate =
        new ProxyLoginGate(sessions, communication, this, platform, configuration, messageResolver);
    Listeners listeners = new Listeners(getProxy(), loginGate, messageResolver);
    ProxyAdminCommand adminCommand =
        new ProxyAdminCommand(
            COMMAND_ALIAS,
            sessions,
            platform,
            configuration,
            configManager::reload,
            messageResolver);

    getProxy().getPluginManager().registerListener(this, listeners);
    getProxy()
        .getPluginManager()
        .registerCommand(
            this,
            new BungeeCommands(
                "CatSeedLoginBungee", ProxyAdminCommand.PERMISSION, adminCommand, COMMAND_ALIAS));
  }

  @Override
  public void runAsync(Runnable task) {
    getProxy().getScheduler().runAsync(this, task);
  }

  @Override
  public void runDelayed(Runnable task, long delay, TimeUnit unit) {
    getProxy().getScheduler().schedule(this, task, delay, unit);
  }
}
