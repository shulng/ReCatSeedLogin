package cc.baka9.catseedlogin.bukkit.player;

import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.bukkit.event.CatSeedPlayerLoginEvent;
import cc.baka9.catseedlogin.bukkit.location.LocationService;
import cc.baka9.catseedlogin.bukkit.platform.BukkitPlatformAdapter;
import cc.baka9.catseedlogin.bukkit.platform.EventPublisher;
import cc.baka9.catseedlogin.bukkit.scheduling.PluginScheduler;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorState;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.repository.AccountRepository;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import org.bukkit.entity.Player;

/** 在线登录会话。所有「玩家是否已登录」的判断都集中在这里。 */
public final class LoginSessions {
  private static final int MAX_STORED_IPS = 10;

  private final LoginPolicySettings settings;
  private final PlayerCache cache;
  private final AccountRepository accounts;
  private final PlayerAccessPolicy accessPolicy;
  private final LocationService locations;
  private final TwoFactorState twoFactorState;
  private final PluginScheduler scheduler;
  private final Set<String> loginPlayers = ConcurrentHashMap.newKeySet();
  private final java.util.logging.Logger logger;
  private final EventPublisher events;

  public LoginSessions(
      LoginPolicySettings settings,
      PlayerCache cache,
      AccountRepository accounts,
      LocationService locations,
      TwoFactorState twoFactorState,
      PlayerAccessPolicy accessPolicy,
      PluginScheduler scheduler,
      java.util.logging.Logger logger,
      EventPublisher events) {
    this.settings = settings;
    this.cache = cache;
    this.accounts = accounts;
    this.locations = locations;
    this.twoFactorState = twoFactorState;
    this.accessPolicy = accessPolicy;
    this.scheduler = scheduler;
    this.logger = logger;
    this.events = events;
  }

  public void add(LoginPlayer player) {
    if (player != null) {
      loginPlayers.add(player.getName());
    }
  }

  public void remove(LoginPlayer player) {
    if (player != null) {
      remove(player.getName());
    }
  }

  public void remove(String name) {
    if (name != null) {
      loginPlayers.remove(name);
    }
  }

  public boolean isLogin(String name) {
    if (twoFactorState.isAwaitingTwoFactor(name)) {
      return false;
    }
    return accessPolicy.canBypassLogin(name) || loginPlayers.contains(name);
  }

  public boolean isRegister(String name) {
    return isBedrockLoginBypass(name) || cache.getIgnoreCase(name) != null;
  }

  /** 基岩版登录旁路：配置开关与 Floodgate 身份的统一判定入口。 */
  public boolean isBedrockLoginBypass(PlayerSnapshot player) {
    return settings.isBedrockLoginBypass() && accessPolicy.isFloodgatePlayer(player);
  }

  public boolean isBedrockLoginBypass(String name) {
    return settings.isBedrockLoginBypass() && accessPolicy.isFloodgatePlayer(name);
  }

  /** 本地回环登录旁路。 */
  public boolean isLoopbackLoginBypass(PlayerSnapshot player) {
    return settings.isLoopbackLoginBypass() && accessPolicy.isLoopbackPlayer(player);
  }

  /** 同 IP 历史登录旁路。 */
  public boolean isLoginWithSameIpBypass(PlayerSnapshot player) {
    return settings.isLoginWithSameIp() && accessPolicy.hasRecentStoredIp(player);
  }

  public boolean hasRecentStoredIp(PlayerSnapshot player) {
    return accessPolicy.hasRecentStoredIp(player);
  }

  public boolean isFloodgatePlayer(PlayerSnapshot player) {
    return accessPolicy.isFloodgatePlayer(player);
  }

  public List<String> getLoggedInNames() {
    return new ArrayList<>(loginPlayers);
  }

  public void recordExitTime(String name) {
    if (name == null) {
      return;
    }
    if (settings.getIpTimeout() != 0 && isLogin(name)) {
      accessPolicy.recordExitTime(name);
    }
  }

  public void onPlayerQuit(String name) {
    recordExitTime(name);
    twoFactorState.removePendingLogin(name);
  }

  public Long getLastLoginTime(String name) {
    LoginPlayer player = cache.getIgnoreCase(name);
    return player == null ? null : player.getLastAction();
  }

  public void completeLogin(PlayerSnapshot snapshot, LoginPlayer loginPlayer) {
    Player player = BukkitPlatformAdapter.resolvePlayer(snapshot);
    add(loginPlayer);
    CatSeedPlayerLoginEvent event =
        new CatSeedPlayerLoginEvent(
            player, loginPlayer.getEmail(), CatSeedPlayerLoginEvent.Result.SUCCESS);
    events.callEvent(event);
    player.sendMessage(MessageKey.LOGIN_SUCCESS.get());
    scheduler.updateInventory(player);
    recordCurrentIp(snapshot, loginPlayer);
    if (settings.isAfterLoginBack() && settings.isCanTpSpawnLocation()) {
      locations
          .getOfflineLocation(player)
          .ifPresent(location -> scheduler.teleport(player, location));
    }
  }

  /** 记录当前连接 IP，最多保留最近 10 个，并异步落库。 */
  public void recordCurrentIp(PlayerSnapshot snapshot, LoginPlayer loginPlayer) {
    if (snapshot == null) {
      return;
    }
    try {
      String currentIp = snapshot.getAddress();
      if (currentIp == null) {
        return;
      }
      List<String> ips = loginPlayer.getIpsList().stream().distinct().collect(Collectors.toList());
      ips.remove(currentIp);
      ips.add(currentIp);
      while (ips.size() > MAX_STORED_IPS) {
        ips.remove(0);
      }
      loginPlayer.setIps(String.join(";", ips));
      scheduler.runTaskAsync(() -> {
        try {
          accounts.update(loginPlayer);
          cache.refresh(loginPlayer.getName());
        } catch (RuntimeException e) {
          logger.warning("保存玩家 IP 失败: " + loginPlayer.getName() + " - " + e.getMessage());
        }
      });
    } catch (RuntimeException e) {
      logger.warning(
          "Failed to record IP for player: " + snapshot.getName() + " - " + e.getMessage());
    }
  }
}
