package cc.baka9.catseedlogin.bukkit.platform;

import java.util.UUID;

/** Floodgate 只读身份端口，收口插件检测与基岩版身份判断。 */
public interface FloodgateGateway {

  /** Floodgate 插件是否已安装。 */
  boolean isAvailable();

  /** Floodgate 玩家名前缀。 */
  String getPlayerPrefix();

  /** 指定 UUID 是否为 Floodgate 基岩版玩家。 */
  boolean isFloodgatePlayer(UUID uniqueId);
}
