package cc.baka9.catseedlogin.bukkit.platform;

import org.bukkit.command.PluginCommand;
import org.bukkit.event.Event;
import org.bukkit.event.Listener;

/** Bukkit 事件与插件注册表端口：业务类不再直接访问 PluginManager / HandlerList。 */
public interface EventPublisher {

  /** 向服务端插件管理器发布一个事件。 */
  void callEvent(Event event);

  /** 为当前插件注册一个监听器。 */
  void registerEvents(Listener listener);

  /** 注销一个监听器的全部事件处理器。 */
  void unregisterAll(Listener listener);

  /** 指定名称的插件是否已安装并启用。 */
  boolean isPluginPresent(String name);

  /** 按 plugin.yml 中的名称查找插件指令。 */
  PluginCommand getPluginCommand(String name);

  /** 禁用当前插件。 */
  void disablePlugin();
}
