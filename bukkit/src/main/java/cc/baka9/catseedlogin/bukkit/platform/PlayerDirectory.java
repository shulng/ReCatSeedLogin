package cc.baka9.catseedlogin.bukkit.platform;

import java.util.Collection;
import java.util.UUID;
import org.bukkit.entity.Player;

/** 在线玩家目录只读端口，收口 Bukkit.getPlayer* 与 Bukkit.getOnlinePlayers 静态入口。 */
public interface PlayerDirectory {

  /** 按名字精确查找在线玩家；不存在返回 null。 */
  Player getPlayerExact(String name);

  /** 按名字查找在线玩家；不存在返回 null。 */
  Player getPlayer(String name);

  /** 按 UUID 查找在线玩家；不存在返回 null。 */
  Player getPlayer(UUID uniqueId);

  /** 当前在线玩家，保持服务端返回的迭代顺序。 */
  Collection<? extends Player> getOnlinePlayers();
}
