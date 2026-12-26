package cc.baka9.catseedlogin.bukkit.module;

/** 一个可独立启停的功能模块。 */
public interface BukkitModule {
  void enable() throws Exception;

  default void disable() throws Exception {}
}
