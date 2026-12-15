package cc.baka9.catseedlogin.bukkit.bootstrap;

import cc.baka9.catseedlogin.bukkit.CatSeedLogin;
import cc.baka9.catseedlogin.bukkit.CatSeedLoginAPI;
import cc.baka9.catseedlogin.bukkit.Communication;
import cc.baka9.catseedlogin.bukkit.application.AdminPlayerApplicationService;
import cc.baka9.catseedlogin.bukkit.application.AdminReloadApplicationService;
import cc.baka9.catseedlogin.bukkit.application.AdminWhitelistApplicationService;
import cc.baka9.catseedlogin.bukkit.application.BindEmailApplicationService;
import cc.baka9.catseedlogin.bukkit.application.BukkitApplicationGateway;
import cc.baka9.catseedlogin.bukkit.application.ChangePasswordApplicationService;
import cc.baka9.catseedlogin.bukkit.application.EmailCodeDelivery;
import cc.baka9.catseedlogin.bukkit.application.LoginApplicationService;
import cc.baka9.catseedlogin.bukkit.application.RegisterApplicationService;
import cc.baka9.catseedlogin.bukkit.application.ResetPasswordApplicationService;
import cc.baka9.catseedlogin.bukkit.application.TwoFactorApplicationPortAdapterFactory;
import cc.baka9.catseedlogin.bukkit.application.TwoFactorApplicationService;
import cc.baka9.catseedlogin.bukkit.command.CommandBindEmail;
import cc.baka9.catseedlogin.bukkit.command.CommandCatSeedLogin;
import cc.baka9.catseedlogin.bukkit.command.CommandChangePassword;
import cc.baka9.catseedlogin.bukkit.command.CommandLogin;
import cc.baka9.catseedlogin.bukkit.command.CommandRegister;
import cc.baka9.catseedlogin.bukkit.command.CommandResetPassword;
import cc.baka9.catseedlogin.bukkit.command.CommandTwoFactor;
import cc.baka9.catseedlogin.bukkit.command.admin.AdminPlayerCommand;
import cc.baka9.catseedlogin.bukkit.command.admin.AdminReloadCommand;
import cc.baka9.catseedlogin.bukkit.command.admin.AdminSettingsCommand;
import cc.baka9.catseedlogin.bukkit.command.admin.AdminSubCommand;
import cc.baka9.catseedlogin.bukkit.command.admin.AdminWhitelistCommand;
import cc.baka9.catseedlogin.bukkit.config.BukkitConfigManager;
import cc.baka9.catseedlogin.bukkit.config.Settings;
import cc.baka9.catseedlogin.bukkit.database.DatabaseManager;
import cc.baka9.catseedlogin.bukkit.email.EmailCodeStore;
import cc.baka9.catseedlogin.bukkit.email.EmailService;
import cc.baka9.catseedlogin.bukkit.listener.BlindingListener;
import cc.baka9.catseedlogin.bukkit.listener.LoginRestrictionListener;
import cc.baka9.catseedlogin.bukkit.listener.PreLoginListener;
import cc.baka9.catseedlogin.bukkit.listener.SessionListener;
import cc.baka9.catseedlogin.bukkit.location.LocationService;
import cc.baka9.catseedlogin.bukkit.module.BukkitModuleManager;
import cc.baka9.catseedlogin.bukkit.module.CommandModule;
import cc.baka9.catseedlogin.bukkit.module.CommandRegistration;
import cc.baka9.catseedlogin.bukkit.module.DatabaseModule;
import cc.baka9.catseedlogin.bukkit.module.IntegrationModule;
import cc.baka9.catseedlogin.bukkit.module.ListenerModule;
import cc.baka9.catseedlogin.bukkit.module.RuntimeModule;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.player.PlayerAccessPolicy;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.bukkit.player.PlayerIpHistory;
import cc.baka9.catseedlogin.bukkit.platform.BukkitLoginCompletion;
import cc.baka9.catseedlogin.bukkit.platform.BukkitPlatformAdapter;
import cc.baka9.catseedlogin.bukkit.protocol.ProtocolBridge;
import cc.baka9.catseedlogin.bukkit.scheduling.PaperPluginScheduler;
import cc.baka9.catseedlogin.bukkit.scheduling.PluginScheduler;
import cc.baka9.catseedlogin.bukkit.task.AutoKickTask;
import cc.baka9.catseedlogin.bukkit.task.LoginReminderTask;
import cc.baka9.catseedlogin.bukkit.task.TaskRegistry;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorLimiter;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorService;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorState;
import cc.baka9.catseedlogin.bukkit.util.TwoFactorMessageUtil;
import cc.baka9.catseedlogin.common.config.ConfigKeys;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import cc.baka9.catseedlogin.common.util.SecretCodec;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;
import org.bukkit.event.Listener;
import org.bukkit.plugin.ServicePriority;
import space.arim.morepaperlib.MorePaperLib;

/** 插件组合根装配器：负责创建对象图，并管理模块的启停。 */
public final class CatSeedLoginBootstrap {
  private final CatSeedLogin plugin;
  private BukkitModuleManager moduleManager;

  public CatSeedLoginBootstrap(CatSeedLogin plugin) {
    this.plugin = plugin;
  }

  public void enable() {
    moduleManager = null;
    Logger logger = plugin.getLogger();
    BukkitPlatformAdapter platform = new BukkitPlatformAdapter(plugin);
    PluginScheduler scheduler = new PaperPluginScheduler(new MorePaperLib(plugin));
    BukkitConfigManager configManager = new BukkitConfigManager(plugin, platform);
    Settings settings = new Settings(configManager);
    MessageResolver messageResolver = configManager.getI18n();

    if (platform.isPluginPresent("floodgate") && settings.isBedrockLoginBypass()) {
      logger.info("检测到floodgate，基岩版兼容已装载");
    }

    DatabaseManager database = null;
    try {
      database = new DatabaseManager(plugin, settings);
      SecretCodec secretCodec;
      try {
        secretCodec = new SecretCodec(plugin.getDataFolder());
      } catch (Exception error) {
        secretCodec = SecretCodec.unavailable(error.getMessage());
      }
      PlayerCache cache = new PlayerCache(database.accounts(), scheduler, logger);
      LocationService locations =
          new LocationService(settings, database.locations(), scheduler, logger, platform);
      TwoFactorState twoFactorState = new TwoFactorState();
      TwoFactorLimiter twoFactorLimiter = new TwoFactorLimiter();
      PlayerAccessPolicy accessPolicy =
          new PlayerAccessPolicy(settings, cache, platform, platform);
      LoginSessions sessions = new LoginSessions(settings, cache, twoFactorState, accessPolicy);
      PlayerIpHistory ipHistory =
          new PlayerIpHistory(database.accounts(), cache::refresh, scheduler::runTaskAsync, logger);
      BukkitLoginCompletion loginCompletion =
          new BukkitLoginCompletion(
              sessions, platform, scheduler, ipHistory, locations, messageResolver);
      TwoFactorMessageUtil messageUtil = new TwoFactorMessageUtil(platform);
      TwoFactorService twoFactorService =
          new TwoFactorService(database.twoFactor(), cache, twoFactorState);
      ProtocolBridge protocol = new ProtocolBridge(plugin, settings, sessions);
      EmailCodeStore emailCodes = new EmailCodeStore();
      EmailService emailService = new EmailService(settings);
      EmailCodeDelivery emailCodeDelivery =
          new EmailCodeDelivery(
              emailService::send, scheduler::runTaskAsync, scheduler::runTask, messageResolver);
      AutoKickTask autoKickTask =
          new AutoKickTask(
              settings, settings, cache, sessions, twoFactorState, platform, messageResolver);
      LoginReminderTask reminderTask =
          new LoginReminderTask(
              settings,
              cache,
              sessions,
              twoFactorState,
              twoFactorLimiter,
              platform,
              messageResolver);
      TaskRegistry taskRegistry = new TaskRegistry(autoKickTask, reminderTask, scheduler);
      Communication communication =
          new Communication(settings, cache, sessions, scheduler, logger, platform);
      BukkitApplicationGateway gateway =
          new BukkitApplicationGateway(
              settings,
              settings,
              cache,
              sessions,
              loginCompletion,
              twoFactorState,
              twoFactorService,
              database.accounts(),
              locations,
              protocol,
              scheduler,
              platform,
              platform);
      TwoFactorApplicationService.Port twoFactorApplicationPortAdapter =
          TwoFactorApplicationPortAdapterFactory.create(
              cache,
              sessions,
              loginCompletion,
              twoFactorState,
              twoFactorLimiter,
              secretCodec,
              database.twoFactor(),
              messageUtil,
              scheduler);
      TwoFactorApplicationService twoFactorApplicationService =
          new TwoFactorApplicationService(
              settings, twoFactorApplicationPortAdapter, logger, messageResolver);
      LoginApplicationService loginService =
          new LoginApplicationService(settings, settings, gateway, logger, messageResolver);
      RegisterApplicationService registerService =
          new RegisterApplicationService(gateway, messageResolver);
      ChangePasswordApplicationService changePasswordService =
          new ChangePasswordApplicationService(gateway, messageResolver);
      BindEmailApplicationService bindEmailService =
          new BindEmailApplicationService(emailCodes, emailCodeDelivery, gateway, messageResolver);
      ResetPasswordApplicationService resetPasswordService =
          new ResetPasswordApplicationService(
              emailCodes, emailCodeDelivery, gateway, messageResolver);
      AdminPlayerApplicationService adminPlayerService =
          new AdminPlayerApplicationService(gateway, messageResolver);
      AdminReloadApplicationService adminReloadService =
          new AdminReloadApplicationService(
              new AdminReloadPort(settings, database, cache, communication),
              logger,
              messageResolver);
      AdminWhitelistApplicationService adminWhitelistService =
          new AdminWhitelistApplicationService(
              new AdminWhitelistPort(settings, configManager), messageResolver);

      List<Listener> listeners =
          Arrays.asList(
              new PreLoginListener(settings, cache, sessions, platform, platform, messageResolver),
              new LoginRestrictionListener(settings, sessions, scheduler),
              new SessionListener(
                  settings,
                  cache,
                  sessions,
                  locations,
                  twoFactorState,
                  autoKickTask,
                  scheduler,
                  messageResolver),
              new BlindingListener(settings, sessions));

      List<AdminSubCommand> adminCommands =
          Arrays.asList(
              new AdminReloadCommand(adminReloadService),
              new AdminPlayerCommand(adminPlayerService),
              new AdminWhitelistCommand(adminWhitelistService),
              new AdminSettingsCommand(settings, configManager, settings::reload, messageResolver));

      CommandCatSeedLogin rootCommand =
          new CommandCatSeedLogin(adminCommands, settings, cache, platform);
      List<CommandRegistration> registrations =
          Arrays.asList(
              new CommandRegistration("login", new CommandLogin(loginService), null),
              new CommandRegistration("register", new CommandRegister(registerService), null),
              new CommandRegistration(
                  "changepassword", new CommandChangePassword(changePasswordService), null),
              new CommandRegistration("bindemail", new CommandBindEmail(bindEmailService), null),
              new CommandRegistration(
                  "resetpassword", new CommandResetPassword(resetPasswordService), null),
              new CommandRegistration(
                  "2fa", new CommandTwoFactor(twoFactorApplicationService, messageResolver), null),
              new CommandRegistration("catseedlogin", rootCommand, rootCommand));

      moduleManager = new BukkitModuleManager(logger);
      moduleManager.register(new DatabaseModule(database, cache));
      moduleManager.register(
          new IntegrationModule(protocol, secretCodec, platform, logger, messageUtil));
      moduleManager.register(
          new ListenerModule(
              listeners,
              settings,
              sessions,
              locations,
              twoFactorState,
              emailCodes,
              platform,
              platform,
              logger));
      moduleManager.register(new CommandModule(registrations, platform));
      moduleManager.register(new RuntimeModule(settings, communication, taskRegistry));
      moduleManager.enableAll();

      plugin.getServer()
          .getServicesManager()
          .register(
              CatSeedLoginAPI.class, new CatSeedLoginAPI(sessions), plugin, ServicePriority.Normal);
    } catch (Exception | LinkageError error) {
      logger.log(Level.SEVERE, "加载功能模块失败", error);
      if (moduleManager == null && database != null) {
        database.close();
      }
      platform.disablePlugin();
    }
  }

  public void disable() {
    plugin.getServer().getServicesManager().unregisterAll(plugin);
    if (moduleManager != null) moduleManager.disableAll();
  }

  private static final class AdminReloadPort implements AdminReloadApplicationService.Port {
    private final Settings settings;
    private final DatabaseManager database;
    private final PlayerCache cache;
    private final Communication communication;

    AdminReloadPort(
        Settings settings,
        DatabaseManager database,
        PlayerCache cache,
        Communication communication) {
      this.settings = settings;
      this.database = database;
      this.cache = cache;
      this.communication = communication;
    }

    @Override
    public void reloadConfiguration() {
      settings.reload();
    }

    @Override
    public void reloadDatabase() throws Exception {
      database.reload(settings);
    }

    @Override
    public void reloadCache() {
      cache.reloadSync();
    }

    @Override
    public void stopCommunication() {
      communication.stop();
    }

    @Override
    public void startCommunication() {
      communication.startAsync();
    }

    @Override
    public boolean isProxyEnabled() {
      return settings.isProxyEnabled();
    }
  }

  private static final class AdminWhitelistPort
      implements AdminWhitelistApplicationService.Port {
    private final Settings settings;
    private final BukkitConfigManager configManager;

    AdminWhitelistPort(Settings settings, BukkitConfigManager configManager) {
      this.settings = settings;
      this.configManager = configManager;
    }

    @Override
    public List<Pattern> getCommandWhiteList() {
      return settings.getCommandWhiteList();
    }

    @Override
    public void setCommandWhiteList(List<String> patterns) {
      configManager.set(ConfigKeys.BEFORE_LOGIN_COMMAND_WHITELIST, patterns);
    }

    @Override
    public void reload() {
      settings.reload();
    }
  }
}
