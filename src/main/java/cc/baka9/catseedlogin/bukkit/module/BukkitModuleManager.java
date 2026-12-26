package cc.baka9.catseedlogin.bukkit.module;

import cc.baka9.catseedlogin.bukkit.Communication;
import cc.baka9.catseedlogin.bukkit.config.Settings;
import cc.baka9.catseedlogin.bukkit.database.DatabaseManager;
import cc.baka9.catseedlogin.bukkit.email.EmailCodeStore;
import cc.baka9.catseedlogin.bukkit.location.LocationService;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.bukkit.protocol.ProtocolBridge;
import cc.baka9.catseedlogin.bukkit.task.TaskRegistry;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorState;
import cc.baka9.catseedlogin.bukkit.util.TwoFactorMessageUtil;
import cc.baka9.catseedlogin.common.util.SecretCodec;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/** 按注册顺序启动、逆序关闭模块。 */
public final class BukkitModuleManager {
  private final List<BukkitModule> modules = new ArrayList<>();
  private final List<BukkitModule> started = new ArrayList<>();
  private final Logger logger;

  public BukkitModuleManager(Logger logger) {
    this.logger = logger;
  }

  public void register(BukkitModule module) {
    modules.add(module);
  }

  public void enableAll() throws Exception {
    try {
      for (BukkitModule module : modules) {
        started.add(module);
        module.enable();
      }
    } catch (Exception | LinkageError error) {
      disableAll();
      throw error;
    }
  }

  public void disableAll() {
    while (!started.isEmpty()) {
      BukkitModule module = started.remove(started.size() - 1);
      try {
        module.disable();
      } catch (Exception | LinkageError error) {
        logger.log(Level.WARNING, "关闭模块时出错", error);
      }
    }
  }

  /** 一个可独立启停的功能模块。 */
  public interface BukkitModule {
    void enable() throws Exception;

    default void disable() throws Exception {}
  }

  /** 数据库连接与账号缓存的生命周期。 */
  public static final class DatabaseModule implements BukkitModule {
    private final DatabaseManager database;
    private final PlayerCache cache;

    public DatabaseModule(DatabaseManager database, PlayerCache cache) {
      this.database = database;
      this.cache = cache;
    }

    @Override
    public void enable() {
      cache.reloadSync();
    }

    @Override
    public void disable() {
      database.close();
    }
  }

  /** 可选集成（ProtocolLib、adventure、密钥文件）。 */
  public static final class IntegrationModule implements BukkitModule {
    private static final String LEGACY_BLINDING_PLUGIN = "CatSeedLoginBlinding";

    private final JavaPlugin plugin;
    private final ProtocolBridge protocol;

    public IntegrationModule(JavaPlugin plugin, ProtocolBridge protocol) {
      this.plugin = plugin;
      this.protocol = protocol;
    }

    @Override
    public void enable() {
      Logger logger = plugin.getLogger();
      TwoFactorMessageUtil.probe();
      try {
        SecretCodec.init(plugin.getDataFolder());
      } catch (Exception error) {
        logger.warning("初始化两步验证密钥文件失败，两步验证将不可用: " + error.getMessage());
      }
      if (plugin.getServer().getPluginManager().getPlugin(LEGACY_BLINDING_PLUGIN) != null) {
        logger.warning("检测到 " + LEGACY_BLINDING_PLUGIN + " 插件，与内置的登录前失明功能冲突！");
        logger.warning(
            "请删除 " + LEGACY_BLINDING_PLUGIN + " 插件，改用 settings.before-login.blinding 控制该功能");
      }
      protocol.initialize();
    }

    @Override
    public void disable() {
      protocol.disable();
    }
  }

  /** 注册拆分后的监听器，并在关闭时保存在线玩家位置、清理内存状态。 */
  public static final class ListenerModule implements BukkitModule {
    private final JavaPlugin plugin;
    private final List<Listener> listeners;
    private final Settings settings;
    private final LoginSessions sessions;
    private final LocationService locations;
    private final TwoFactorState twoFactorState;
    private final EmailCodeStore emailCodes;

    public ListenerModule(
        JavaPlugin plugin,
        List<Listener> listeners,
        Settings settings,
        LoginSessions sessions,
        LocationService locations,
        TwoFactorState twoFactorState,
        EmailCodeStore emailCodes) {
      this.plugin = plugin;
      this.listeners = listeners;
      this.settings = settings;
      this.sessions = sessions;
      this.locations = locations;
      this.twoFactorState = twoFactorState;
      this.emailCodes = emailCodes;
    }

    @Override
    public void enable() {
      for (Listener listener : listeners) {
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
      }
    }

    @Override
    public void disable() {
      for (Listener listener : listeners) HandlerList.unregisterAll(listener);
      twoFactorState.clear();
      emailCodes.clear();
      for (Player player : plugin.getServer().getOnlinePlayers()) {
        if (sessions.isLogin(player.getName())
            && (!player.isDead() || settings.isDeathStateQuitRecordLocation())) {
          try {
            locations.saveSync(player);
          } catch (Exception e) {
            plugin.getLogger().warning("保存玩家离线位置失败: " + player.getName());
          }
        }
      }
    }
  }

  /** 把组合根构造好的指令绑定到 plugin.yml 中的指令名。 */
  public static final class CommandModule implements BukkitModule {
    private final JavaPlugin plugin;
    private final List<CommandRegistration> registrations;

    public CommandModule(JavaPlugin plugin, List<CommandRegistration> registrations) {
      this.plugin = plugin;
      this.registrations = registrations;
    }

    @Override
    public void enable() {
      for (CommandRegistration registration : registrations) {
        PluginCommand command = plugin.getServer().getPluginCommand(registration.name());
        if (command != null) {
          command.setExecutor(registration.executor());
          command.setTabCompleter(registration.completer());
        }
      }
    }
  }

  /** 一个 Bukkit 指令的注册描述。 */
  public static final class CommandRegistration {
    private final String name;
    private final CommandExecutor executor;
    private final TabCompleter completer;

    public CommandRegistration(String name, CommandExecutor executor, TabCompleter completer) {
      this.name = name;
      this.executor = executor;
      this.completer = completer;
    }

    public String name() {
      return name;
    }

    public CommandExecutor executor() {
      return executor;
    }

    public TabCompleter completer() {
      return completer;
    }
  }

  /** 通信服务与周期任务的生命周期。 */
  public static final class RuntimeModule implements BukkitModule {
    private final Settings settings;
    private final Communication communication;
    private final TaskRegistry taskRegistry;

    public RuntimeModule(Settings settings, Communication communication, TaskRegistry taskRegistry) {
      this.settings = settings;
      this.communication = communication;
      this.taskRegistry = taskRegistry;
    }

    @Override
    public void enable() {
      if (settings.isProxyEnabled()) communication.startAsync();
      taskRegistry.startAll();
    }

    @Override
    public void disable() {
      taskRegistry.cancelAll();
      communication.stop();
    }
  }
}
