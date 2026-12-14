package cc.baka9.catseedlogin.velocity;

import cc.baka9.catseedlogin.common.i18n.I18n;
import cc.baka9.catseedlogin.common.proxy.LoginSessionRegistry;
import cc.baka9.catseedlogin.common.proxy.ProxyAdminCommand;
import cc.baka9.catseedlogin.common.proxy.ProxyLoginGate;
import cc.baka9.catseedlogin.common.proxy.ProxyTaskScheduler;
import cc.baka9.catseedlogin.velocity.config.VelocityConfigManager;
import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.plugin.Plugin;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;

@Plugin(
    id = "catseedlogin",
    name = "CatSeedLogin",
    version = "${version}",
    description = "CatSeedLogin的Velocity适配版本，提供跨服登录验证功能",
    authors = {"shulng"})
public class PluginMain implements ProxyTaskScheduler {

  private final ProxyServer proxyServer;
  private final Logger logger;
  private final Path dataDirectory;
  private VelocityConfigManager configManager;
  private VelocityCommunication communication;
  private VelocityProxyAdapter proxyAdapter;
  private Listeners listeners;
  private LoginSessionRegistry sessionRegistry;

  @Inject
  public PluginMain(ProxyServer proxyServer, Logger logger, @DataDirectory Path dataDirectory) {
    this.proxyServer = proxyServer;
    this.logger = logger;
    this.dataDirectory = dataDirectory;
  }

  public Path getDataDirectory() {
    return dataDirectory;
  }

  public ProxyServer getProxyServer() {
    return proxyServer;
  }

  public Logger getLogger() {
    return logger;
  }

  @Subscribe
  public void onProxyInitialization(ProxyInitializeEvent event) {
    configManager = new VelocityConfigManager(this);
    communication = new VelocityCommunication(configManager, logger);
    sessionRegistry = new LoginSessionRegistry();
    proxyAdapter = new VelocityProxyAdapter(this);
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
    listeners = new Listeners(proxyServer, loginGate);
    ProxyAdminCommand adminCommand =
        new ProxyAdminCommand(
            "cslv",
            sessionRegistry,
            proxyAdapter,
            proxyAdapter,
            proxyAdapter,
            configManager::reload,
            proxyAdapter);

    proxyServer.getEventManager().register(this, listeners);

    proxyServer
        .getCommandManager()
        .register(
            proxyServer
                .getCommandManager()
                .metaBuilder("CatSeedLoginVelocity")
                .aliases("cslv")
                .build(),
            new Commands(adminCommand));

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

  public VelocityConfigManager getConfigManager() {
    return configManager;
  }

  public I18n getI18n() {
    return configManager.getI18n();
  }

  public VelocityCommunication getCommunication() {
    return communication;
  }

  public LoginSessionRegistry getSessionRegistry() {
    return sessionRegistry;
  }
}
