package cc.baka9.catseedlogin.bukkit.command.admin;

import cc.baka9.catseedlogin.bukkit.Communication;
import cc.baka9.catseedlogin.bukkit.config.DatabaseSettings;
import cc.baka9.catseedlogin.bukkit.config.ProxySettings;
import cc.baka9.catseedlogin.bukkit.database.DatabaseManager;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import java.util.logging.Logger;
import org.bukkit.command.CommandSender;

/** 重载配置并重建数据库连接与代理通信。 */
public final class AdminReloadCommand implements AdminSubCommand {
  private final ProxySettings proxySettings;
  private final DatabaseSettings databaseSettings;
  private final Runnable reloadAction;
  private final DatabaseManager database;
  private final PlayerCache cache;
  private final Communication communication;
  private final Logger logger;

  public AdminReloadCommand(
      ProxySettings proxySettings,
      DatabaseSettings databaseSettings,
      Runnable reloadAction,
      DatabaseManager database,
      PlayerCache cache,
      Communication communication,
      Logger logger) {
    this.proxySettings = proxySettings;
    this.databaseSettings = databaseSettings;
    this.reloadAction = reloadAction;
    this.database = database;
    this.cache = cache;
    this.communication = communication;
    this.logger = logger;
  }

  @Override
  public boolean execute(CommandSender sender, String[] args) {
    if (args.length == 0 || !args[0].equalsIgnoreCase("reload")) {
      return false;
    }
    reloadAction.run();
    try {
      database.reload(databaseSettings);
      cache.reloadSync();
    } catch (Exception e) {
      logger.warning("§c加载数据库时出错");
      e.printStackTrace();
    }
    try {
      // 同步关闭监听端口，确保紧接着的重新启动不会复用仍未释放的 ServerSocket。
      communication.stop();
    } catch (Exception e) {
      logger.warning("§c停止通信服务时出错");
      e.printStackTrace();
    }
    if (proxySettings.isProxyEnabled()) {
      try {
        communication.startAsync();
      } catch (Exception e) {
        logger.warning("§c启动通信服务时出错");
        e.printStackTrace();
      }
    }
    sender.sendMessage(MessageKey.CONFIG_RELOADED_MSG.get());
    return true;
  }
}
