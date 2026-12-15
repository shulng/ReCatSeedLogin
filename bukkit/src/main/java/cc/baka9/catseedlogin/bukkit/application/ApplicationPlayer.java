package cc.baka9.catseedlogin.bukkit.application;

import java.util.UUID;

/** 应用服务看到的命令玩家视图；仅暴露纯 Java 数据与消息出口。 */
public interface ApplicationPlayer {
  String getName();

  UUID getUniqueId();

  String getAddress();

  boolean isOnline();

  void sendMessage(String message);
}
