package cc.baka9.catseedlogin.bukkit.module;

import cc.baka9.catseedlogin.bukkit.database.DatabaseManager;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;

/** 数据库连接与账号缓存的生命周期。 */
public final class DatabaseModule implements BukkitModule {
  private final DatabaseManager database;
  private final PlayerCache cache;

  public DatabaseModule(DatabaseManager database, PlayerCache cache) {
    this.database = database;
    this.cache = cache;
  }

  @Override
  public void enable() {
    cache.reloadSync();
  }

  @Override
  public void disable() {
    database.close();
  }
}
