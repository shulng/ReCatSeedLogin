package cc.baka9.catseedlogin.bukkit.application;

import cc.baka9.catseedlogin.common.model.LoginPlayer;

/** 登录态收尾及登录后玩家状态恢复能力：清理旧登录态、传送出生点并重置客户端状态。 */
public interface PostLoginEffectPort {
  void removeLogin(LoginPlayer loginPlayer);

  boolean isCanTpSpawnLocation();

  void teleportToSpawn(ApplicationPlayer player);

  boolean isProtocolAvailable();

  void sendBlankInventory(ApplicationPlayer player);
}
