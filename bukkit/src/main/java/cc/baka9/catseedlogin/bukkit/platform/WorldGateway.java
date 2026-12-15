package cc.baka9.catseedlogin.bukkit.platform;

import java.util.List;
import java.util.logging.Logger;
import org.bukkit.World;

/** 世界读取端口，收口 Bukkit.getWorld / Bukkit.getWorlds 与默认世界解析。 */
public interface WorldGateway {

  /** 按世界名查找已加载世界；不存在返回 null。 */
  World getWorld(String name);

  /** 已加载世界列表，保持服务端返回的顺序。 */
  List<World> getWorlds();

  /** 读取 server.properties 的 level-name 解析默认世界，失败时按原逻辑回退到第一个世界。 */
  World getDefaultWorld(Logger logger);
}
