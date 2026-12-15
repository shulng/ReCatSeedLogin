package cc.baka9.catseedlogin.bukkit.player;

import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.repository.AccountRepository;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.logging.Logger;

/** 维护登录旁路读取的最近连接 IP，并异步保存账号。 */
public final class PlayerIpHistory {
  private static final int MAX_STORED_IPS = 10;

  private final AccountRepository accounts;
  private final Consumer<String> refreshCache;
  private final Executor asyncExecutor;
  private final Logger logger;

  public PlayerIpHistory(
      AccountRepository accounts,
      Consumer<String> refreshCache,
      Executor asyncExecutor,
      Logger logger) {
    this.accounts = accounts;
    this.refreshCache = refreshCache;
    this.asyncExecutor = asyncExecutor;
    this.logger = logger;
  }

  /** 当前地址移到历史末尾，保存成功后刷新账号缓存。 */
  public void record(PlayerSnapshot player, LoginPlayer account) {
    String currentIp = player == null ? null : player.getAddress();
    if (currentIp == null) {
      return;
    }
    try {
      List<String> ips = new ArrayList<>(new LinkedHashSet<>(account.getIpsList()));
      ips.remove(currentIp);
      ips.add(currentIp);
      int first = Math.max(0, ips.size() - MAX_STORED_IPS);
      account.setIps(String.join(";", ips.subList(first, ips.size())));
      asyncExecutor.execute(() -> persist(account));
    } catch (RuntimeException error) {
      logger.warning(
          "Failed to record IP for player: " + player.getName() + " - " + error.getMessage());
    }
  }

  private void persist(LoginPlayer account) {
    try {
      accounts.update(account);
      refreshCache.accept(account.getName());
    } catch (RuntimeException error) {
      logger.warning("保存玩家 IP 失败: " + account.getName() + " - " + error.getMessage());
    }
  }
}
