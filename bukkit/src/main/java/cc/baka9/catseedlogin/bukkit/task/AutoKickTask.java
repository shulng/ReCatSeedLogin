package cc.baka9.catseedlogin.bukkit.task;

import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.bukkit.config.TwoFactorSettings;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.bukkit.platform.PlayerDirectory;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorState;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.entity.Player;

/** 未登录自动踢出。两步验证等待时间与普通登录超时分开计算。 */
public final class AutoKickTask implements Runnable {
  private final LoginPolicySettings loginSettings;
  private final TwoFactorSettings twoFactorSettings;
  private final PlayerCache cache;
  private final LoginSessions sessions;
  private final TwoFactorState twoFactorState;
  private final PlayerDirectory players;
  private final MessageResolver messageResolver;
  private final Map<String, Long> joinTimes = new ConcurrentHashMap<>();

  public AutoKickTask(
      LoginPolicySettings loginSettings,
      TwoFactorSettings twoFactorSettings,
      PlayerCache cache,
      LoginSessions sessions,
      TwoFactorState twoFactorState,
      PlayerDirectory players,
      MessageResolver messageResolver) {
    this.loginSettings = loginSettings;
    this.twoFactorSettings = twoFactorSettings;
    this.cache = cache;
    this.sessions = sessions;
    this.twoFactorState = twoFactorState;
    this.players = players;
    this.messageResolver = messageResolver;
  }

  @Override
  public void run() {
    int autoKick = loginSettings.getAutoKick();
    if (!cache.isLoaded() || autoKick < 1) return;
    long now = System.currentTimeMillis();
    for (Player player : players.getOnlinePlayers()) {
      try {
        checkPlayer(player, autoKick, now);
      } catch (Exception e) {
        joinTimes.remove(player.getName());
        e.printStackTrace();
      }
    }
  }

  private void checkPlayer(Player player, int autoKick, long now) {
    String name = player.getName();
    if (sessions.isLogin(name)) {
      joinTimes.remove(name);
      return;
    }
    TwoFactorState.PendingLogin pending = twoFactorState.getPendingLogin(name);
    if (pending != null) {
      int pendingTimeout = twoFactorSettings.getTwoFactorPendingTimeout();
      long timeoutSeconds = pendingTimeout > 0 ? pendingTimeout : autoKick;
      if (now - pending.getTimestamp() > timeoutSeconds * 1000L) {
        player.kickPlayer(
            messageResolver
                .resolve(MessageKey.AUTO_KICK)
                .replace("{time}", String.valueOf(timeoutSeconds)));
      }
      return;
    }
    Long first = joinTimes.putIfAbsent(name, now);
    long since = first == null ? now : first;
    if (now - since > autoKick * 1000L) {
      player.kickPlayer(
          messageResolver
              .resolve(MessageKey.AUTO_KICK)
              .replace("{time}", String.valueOf(autoKick)));
      joinTimes.remove(name);
    }
  }

  public void removePlayer(String name) {
    joinTimes.remove(name);
  }
}
