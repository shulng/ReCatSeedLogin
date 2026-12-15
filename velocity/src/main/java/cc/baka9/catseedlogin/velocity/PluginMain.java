package cc.baka9.catseedlogin.velocity;

import cc.baka9.catseedlogin.common.communication.SocketProxyCommunication;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import cc.baka9.catseedlogin.common.proxy.LoginSessionRegistry;
import cc.baka9.catseedlogin.common.proxy.ProxyAdminCommand;
import cc.baka9.catseedlogin.common.proxy.ProxyConfigManager;
import cc.baka9.catseedlogin.common.proxy.ProxyConfiguration;
import cc.baka9.catseedlogin.common.proxy.ProxyLoginGate;
import cc.baka9.catseedlogin.common.proxy.ProxyTaskScheduler;
import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.slf4j.Logger;

@Plugin(
    id = "catseedlogin",
    name = "CatSeedLogin",
    version = "${version}",
    description = "CatSeedLogin的Velocity适配版本，提供跨服登录验证功能",
    authors = {"shulng"})
public class PluginMain implements ProxyTaskScheduler {

  private static final String COMMAND_ALIAS = "cslv";

  private final ProxyServer proxyServer;
  private final Logger logger;
  private final Path dataDirectory;

  @Inject
  public PluginMain(ProxyServer proxyServer, Logger logger, @DataDirectory Path dataDirectory) {
    this.proxyServer = proxyServer;
    this.logger = logger;
    this.dataDirectory = dataDirectory;
  }

  @Subscribe
  public void onProxyInitialization(ProxyInitializeEvent event) {
    ProxyConfigManager configManager =
        new ProxyConfigManager(
            dataDirectory.toFile(), getClass().getClassLoader()::getResourceAsStream);
    configManager.reload();

    Supplier<ProxyConfiguration> configuration = configManager::snapshot;
    MessageResolver messageResolver = configManager.getI18n();
    LoginSessionRegistry sessions = new LoginSessionRegistry();
    VelocityProxyAdapter platform = new VelocityProxyAdapter(proxyServer, logger);
    SocketProxyCommunication communication =
        new SocketProxyCommunication(configuration, platform, messageResolver);
    ProxyLoginGate loginGate =
        new ProxyLoginGate(sessions, communication, this, platform, configuration, messageResolver);
    Listeners listeners = new Listeners(proxyServer, loginGate, messageResolver);
    ProxyAdminCommand adminCommand =
        new ProxyAdminCommand(
            COMMAND_ALIAS,
            sessions,
            platform,
            configuration,
            configManager::reload,
            messageResolver);

    proxyServer.getEventManager().register(this, listeners);

    proxyServer
        .getCommandManager()
        .register(
            proxyServer
                .getCommandManager()
                .metaBuilder("CatSeedLoginVelocity")
                .aliases(COMMAND_ALIAS)
                .build(),
            new Commands(adminCommand, messageResolver));

    logger.info("CatSeedLogin-Velocity has been enabled!");
  }

  @Override
  public void runAsync(Runnable task) {
    proxyServer.getScheduler().buildTask(this, task).schedule();
  }

  @Override
  public void runDelayed(Runnable task, long delay, TimeUnit unit) {
    proxyServer.getScheduler().buildTask(this, task).delay(delay, unit).schedule();
  }
}
