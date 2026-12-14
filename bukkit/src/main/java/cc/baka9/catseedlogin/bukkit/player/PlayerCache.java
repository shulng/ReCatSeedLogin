package cc.baka9.catseedlogin.bukkit.player;

import cc.baka9.catseedlogin.bukkit.scheduling.PluginScheduler;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.repository.AccountRepository;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

/** 账号内存缓存。数据库仍是唯一事实来源，缓存只加速登录前查询。 */
public final class PlayerCache {
  private final AccountRepository accounts;
  private final PluginScheduler scheduler;
  private final Logger logger;
  private volatile Map<String, LoginPlayer> players = new ConcurrentHashMap<>();
  private volatile boolean loaded;

  public PlayerCache(AccountRepository accounts, PluginScheduler scheduler, Logger logger) {
    this.accounts = accounts;
    this.scheduler = scheduler;
    this.logger = logger;
  }

  public boolean isLoaded() {
    return loaded;
  }

  public LoginPlayer getIgnoreCase(String name) {
    return name == null ? null : players.get(name.toLowerCase(java.util.Locale.ROOT));
  }

  public List<LoginPlayer> getAll() {
    return new ArrayList<>(players.values());
  }

  public List<LoginPlayer> snapshot() {
    return Collections.unmodifiableList(getAll());
  }

  /** 异步重建全部缓存，启动阶段使用。 */
  public void reloadAsync() {
    loaded = false;
    scheduler.runTaskAsync(this::reloadSync);
  }

  /** 同步重建全部缓存，重载配置时使用。 */
  public void reloadSync() {
    try {
      Map<String, LoginPlayer> next = new ConcurrentHashMap<>();
      for (LoginPlayer player : accounts.findAll()) {
        next.put(player.getName().toLowerCase(java.util.Locale.ROOT), player);
      }
      players = next;
      loaded = true;
      logger.info("缓存加载 " + players.size() + " 个数据");
    } catch (RuntimeException e) {
      logger.warning("数据库错误,无法更新缓存!");
      e.printStackTrace();
    }
  }

  /** 异步刷新单个账号。 */
  public void refresh(String name) {
    scheduler.runTaskAsync(() -> refreshSync(name));
  }

  public void refreshSync(String name) {
    try {
      LoginPlayer player = accounts.find(name);
      String key = name.toLowerCase(java.util.Locale.ROOT);
      if (player != null) {
        players.put(key, player);
      } else {
        players.remove(key);
      }
    } catch (RuntimeException e) {
      logger.warning("数据库错误,无法更新缓存!");
      e.printStackTrace();
    }
  }
}
