package cc.baka9.catseedlogin.bukkit.player;

/** 按名字读取在线玩家快照的只读端口。 */
public interface PlayerLookupGateway {

  /** 按名字精确查找在线玩家快照；不存在返回 null。 */
  PlayerSnapshot findExact(String name);
}
