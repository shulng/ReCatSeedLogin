package cc.baka9.catseedlogin.bukkit.application;

import java.util.UUID;

/** 在线玩家查询与处置能力；按名称与按 UUID 的查询成员集不同，分列为两个独立接口。 */
public interface OnlinePlayerPort {
  ApplicationPlayer findOnline(String name);

  /** 按 UUID 查询在线玩家；与按名称重载不是同一组能力。 */
  interface ByUniqueId {
    ApplicationPlayer findOnline(UUID uniqueId);
  }

  /** 将玩家踢出并展示指定消息。 */
  interface Kick {
    void kickPlayer(ApplicationPlayer player, String message);
  }
}
