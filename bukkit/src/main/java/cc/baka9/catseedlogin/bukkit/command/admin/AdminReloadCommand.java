package cc.baka9.catseedlogin.bukkit.command.admin;

import cc.baka9.catseedlogin.bukkit.Cache;
import cc.baka9.catseedlogin.bukkit.Communication;
import cc.baka9.catseedlogin.bukkit.Config;
import cc.baka9.catseedlogin.bukkit.PluginContext;
import cc.baka9.catseedlogin.bukkit.database.MySQL;
import cc.baka9.catseedlogin.bukkit.database.SQLite;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import org.bukkit.command.CommandSender;

/** 重载配置并重建数据库连接与代理通信。 */
public final class AdminReloadCommand implements AdminSubCommand {

  @Override
  public boolean execute(CommandSender sender, String[] args) {
    if (args.length == 0 || !args[0].equalsIgnoreCase("reload")) return false;
    Config.reload();
    try {
      PluginContext.getSql().closeConnection();
    } catch (Exception e) {
      PluginContext.getLogger().warning("§c关闭旧数据库连接时出错");
      e.printStackTrace();
    }
    PluginContext.setSql(
        Config.MySQL.Enable
            ? new MySQL(PluginContext.getPlugin())
            : new SQLite(PluginContext.getPlugin()));
    try {
      PluginContext.getSql().init();
      Cache.refreshAllSync();
    } catch (Exception e) {
      PluginContext.getLogger().warning("§c加载数据库时出错");
      e.printStackTrace();
    }
    try {
      Communication.socketServerStopAsync();
    } catch (Exception e) {
      PluginContext.getLogger().warning("§c停止通信服务时出错");
      e.printStackTrace();
    }
    if (Config.BungeeCord.Enable) {
      try {
        Communication.socketServerStartAsync();
      } catch (Exception e) {
        PluginContext.getLogger().warning("§c启动通信服务时出错");
        e.printStackTrace();
      }
    }
    sender.sendMessage(MessageKey.CONFIG_RELOADED_MSG.get());
    return true;
  }
}
