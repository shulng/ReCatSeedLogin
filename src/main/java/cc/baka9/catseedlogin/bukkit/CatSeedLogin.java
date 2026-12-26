package cc.baka9.catseedlogin.bukkit;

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
import cc.baka9.catseedlogin.bukkit.module.BukkitModuleManager.CommandModule;
import cc.baka9.catseedlogin.bukkit.module.BukkitModuleManager.CommandRegistration;
import cc.baka9.catseedlogin.bukkit.module.BukkitModuleManager.DatabaseModule;
import cc.baka9.catseedlogin.bukkit.module.BukkitModuleManager.IntegrationModule;
import cc.baka9.catseedlogin.bukkit.module.BukkitModuleManager.ListenerModule;
import cc.baka9.catseedlogin.bukkit.module.BukkitModuleManager.RuntimeModule;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.bukkit.protocol.ProtocolBridge;
import cc.baka9.catseedlogin.bukkit.task.TaskRegistry.AutoKickTask;
import cc.baka9.catseedlogin.bukkit.task.TaskRegistry.LoginReminderTask;
import cc.baka9.catseedlogin.bukkit.task.TaskRegistry;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorLimiter;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorService;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorState;
import cc.baka9.catseedlogin.common.i18n.I18n;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.event.Listener;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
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
import cc.baka9.catseedlogin.bukkit.module.BukkitModuleManager.CommandModule;
import cc.baka9.catseedlogin.bukkit.module.BukkitModuleManager.CommandRegistration;
import cc.baka9.catseedlogin.bukkit.module.BukkitModuleManager.DatabaseModule;
import cc.baka9.catseedlogin.bukkit.module.BukkitModuleManager.IntegrationModule;
import cc.baka9.catseedlogin.bukkit.module.BukkitModuleManager.ListenerModule;
import cc.baka9.catseedlogin.bukkit.module.BukkitModuleManager.RuntimeModule;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.bukkit.protocol.ProtocolBridge;
import cc.baka9.catseedlogin.bukkit.task.TaskRegistry;
import cc.baka9.catseedlogin.bukkit.task.TaskRegistry.AutoKickTask;
import cc.baka9.catseedlogin.bukkit.task.TaskRegistry.LoginReminderTask;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorLimiter;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorService;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorState;
import cc.baka9.catseedlogin.common.i18n.I18n;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.event.Listener;
import org.bukkit.plugin.ServicePriority;
import org.bukkit.plugin.java.JavaPlugin;
import space.arim.morepaperlib.MorePaperLib;

/** 插件组合根：创建全部服务并把它们交给可独立启停的模块。 */
public class CatSeedLogin extends JavaPlugin {
  private BukkitConfigManager configManager;
  private Settings settings;
  private BukkitModuleManager moduleManager;

  @Override
  public void onEnable() {
    moduleManager = null;
    CatScheduler.init(new MorePaperLib(this));
    configManager = new BukkitConfigManager(this);
    settings = new Settings(configManager);

    if (Bukkit.getPluginManager().getPlugin("floodgate") != null
        && settings.isBedrockLoginBypass()) {
      getLogger().info("检测到floodgate，基岩版兼容已装载");
    }

    DatabaseManager database = null;
    try {
      database = new DatabaseManager(this, settings);
      PlayerCache cache = new PlayerCache(database.accounts(), getLogger());
      LocationService locations = new LocationService(settings, database.locations(), getLogger());
      TwoFactorState twoFactorState = new TwoFactorState();
      TwoFactorLimiter twoFactorLimiter = new TwoFactorLimiter();
      LoginSessions sessions =
          new LoginSessions(
              settings, cache, database.accounts(), locations, twoFactorState, getLogger());
      TwoFactorService twoFactorService =
          new TwoFactorService(
              settings,
              cache,
              sessions,
              database.twoFactor(),
              twoFactorState,
              twoFactorLimiter,
              getLogger());
      ProtocolBridge protocol = new ProtocolBridge(this, settings, sessions);
      EmailCodeStore emailCodes = new EmailCodeStore();
      EmailService emailService = new EmailService(settings);
      AutoKickTask autoKickTask = new AutoKickTask(settings, cache, sessions, twoFactorState);
      LoginReminderTask reminderTask =
          new LoginReminderTask(settings, cache, sessions, twoFactorState, twoFactorLimiter);
      TaskRegistry taskRegistry = new TaskRegistry(autoKickTask, reminderTask);
      Communication communication = new Communication(settings, cache, sessions, getLogger());

      List<Listener> listeners =
          Arrays.asList(
              new PreLoginListener(settings, cache, sessions),
              new LoginRestrictionListener(settings, sessions),
              new SessionListener(
                  settings, cache, sessions, locations, twoFactorState, autoKickTask),
              new BlindingListener(settings, sessions));

      List<AdminSubCommand> adminCommands =
          Arrays.asList(
              new AdminReloadCommand(settings, database, cache, communication, getLogger()),
              new AdminPlayerCommand(
                  settings,
                  cache,
                  sessions,
                  database.accounts(),
                  twoFactorService,
                  locations,
                  protocol,
                  getLogger()),
              new AdminWhitelistCommand(settings),
              new AdminSettingsCommand(settings));

      CommandCatSeedLogin rootCommand = new CommandCatSeedLogin(adminCommands, settings, cache);
      List<CommandRegistration> registrations =
          Arrays.asList(
              new CommandRegistration(
                  "login",
                  new CommandLogin(
                      settings, cache, sessions, twoFactorState, database.accounts(), getLogger()),
                  null),
              new CommandRegistration(
                  "register",
                  new CommandRegister(settings, cache, sessions, database.accounts()),
                  null),
              new CommandRegistration(
                  "changepassword",
                  new CommandChangePassword(
                      settings, cache, sessions, database.accounts(), locations, protocol),
                  null),
              new CommandRegistration(
                  "bindemail",
                  new CommandBindEmail(
                      settings, cache, sessions, emailCodes, emailService, database.accounts()),
                  null),
              new CommandRegistration(
                  "resetpassword",
                  new CommandResetPassword(
                      settings,
                      cache,
                      sessions,
                      emailCodes,
                      emailService,
                      database.accounts(),
                      locations,
                      protocol),
                  null),
              new CommandRegistration("2fa", new CommandTwoFactor(twoFactorService), null),
              new CommandRegistration("catseedlogin", rootCommand, rootCommand));

      moduleManager = new BukkitModuleManager(getLogger());
      moduleManager.register(new DatabaseModule(database, cache));
      moduleManager.register(new IntegrationModule(this, protocol));
      moduleManager.register(
          new ListenerModule(
              this, listeners, settings, sessions, locations, twoFactorState, emailCodes));
      moduleManager.register(new CommandModule(this, registrations));
      moduleManager.register(new RuntimeModule(settings, communication, taskRegistry));
      moduleManager.enableAll();

      getServer()
          .getServicesManager()
          .register(
              CatSeedLoginAPI.class, new CatSeedLoginAPI(sessions), this, ServicePriority.Normal);
    } catch (Exception | LinkageError error) {
      getLogger().log(Level.SEVERE, "加载功能模块失败", error);
      if (moduleManager == null && database != null) {
        database.close();
      }
      getServer().getPluginManager().disablePlugin(this);
    }
  }

  @Override
  public void onDisable() {
    getServer().getServicesManager().unregisterAll(this);
    if (moduleManager != null) moduleManager.disableAll();
  }

  public void runTaskAsync(Runnable runnable) {
    if (runnable != null) CatScheduler.runTaskAsync(runnable);
  }

  public BukkitConfigManager getConfigManager() {
    return configManager;
  }

  public Settings getSettings() {
    return settings;
  }

  public I18n getI18n() {
    return configManager.getI18n();
  }
}
