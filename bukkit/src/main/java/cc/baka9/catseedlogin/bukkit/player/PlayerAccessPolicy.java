package cc.baka9.catseedlogin.bukkit.player;

import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.util.ValidationUtil;
import java.net.InetAddress;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.geysermc.floodgate.api.FloodgateApi;

/** 登录旁路判定：基岩版、同 IP 历史、本地回环。 */
public final class PlayerAccessPolicy {
  private final LoginPolicySettings settings;
  private final PlayerCache cache;
  private final Map<String, Long> exitTimes = new ConcurrentHashMap<>();

  public PlayerAccessPolicy(LoginPolicySettings settings, PlayerCache cache) {
    this.settings = settings;
    this.cache = cache;
  }

  /** 记录玩家退服时刻，供同 IP 历史旁路的时间窗口判定使用。 */
  public void recordExitTime(String name) {
    if (name != null) {
      exitTimes.put(name, System.currentTimeMillis());
    }
  }

  public boolean canBypassLogin(String name) {
    Player player = Bukkit.getPlayerExact(name);
    return (settings.isBedrockLoginBypass() && isFloodgatePlayer(name))
        || (settings.isLoginWithSameIp() && player != null && hasRecentStoredIp(player))
        || (settings.isLoopbackLoginBypass() && isLoopbackPlayer(name));
  }

  public boolean isFloodgatePlayer(String name) {
    Player player = Bukkit.getPlayerExact(name);
    return player != null && isFloodgatePlayer(player);
  }

  public boolean isFloodgatePlayer(Player player) {
    try {
      return Bukkit.getPluginManager().getPlugin("floodgate") != null
          && FloodgateApi.getInstance().isFloodgatePlayer(player.getUniqueId());
    } catch (Exception e) {
      return false;
    }
  }

  public boolean isLoopbackPlayer(String name) {
    Player player = Bukkit.getPlayerExact(name);
    return player != null && isLoopbackPlayer(player);
  }

  public boolean isLoopbackPlayer(Player player) {
    String ip = playerIp(player);
    return ip != null && ValidationUtil.isLoopbackAddress(ip);
  }

  /** 当前连接 IP 是否出现在最近一次退服前记录的历史 IP 中。 */
  public boolean hasRecentStoredIp(Player player) {
    String currentIp = playerIp(player);
    if (currentIp == null || ValidationUtil.isLoopbackAddress(currentIp)) {
      return false;
    }
    LoginPlayer stored = cache.getIgnoreCase(player.getName());
    if (stored == null) {
      return false;
    }
    List<String> storedIps = stored.getIpsList();
    Long exitTime = exitTimes.get(player.getName());
    if (settings.getIpTimeout() == 0) {
      return storedIps.contains(currentIp);
    }
    return exitTime != null
        && storedIps.contains(currentIp)
        && System.currentTimeMillis() - exitTime <= (long) settings.getIpTimeout() * 60L * 1000L;
  }

  public static String playerIp(Player player) {
    return Optional.ofNullable(player)
        .map(Player::getAddress)
        .map(addr -> addr.getAddress())
        .map(InetAddress::getHostAddress)
        .orElse(null);
  }
}
