package cc.baka9.catseedlogin.bukkit.task;

import cc.baka9.catseedlogin.bukkit.config.TwoFactorSettings;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.bukkit.platform.PlayerDirectory;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorLimiter;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorState;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import org.bukkit.entity.Player;

/** 周期性提醒未登录玩家，并清理过期的两步验证失败计数。 */
public final class LoginReminderTask implements Runnable {
  private final TwoFactorSettings settings;
  private final PlayerCache cache;
  private final LoginSessions sessions;
  private final TwoFactorState twoFactorState;
  private final TwoFactorLimiter limiter;
  private final PlayerDirectory players;
  private final MessageResolver messageResolver;

  public LoginReminderTask(
      TwoFactorSettings settings,
      PlayerCache cache,
      LoginSessions sessions,
      TwoFactorState twoFactorState,
      TwoFactorLimiter limiter,
      PlayerDirectory players,
      MessageResolver messageResolver) {
    this.settings = settings;
    this.cache = cache;
    this.sessions = sessions;
    this.twoFactorState = twoFactorState;
    this.limiter = limiter;
    this.players = players;
    this.messageResolver = messageResolver;
  }

  @Override
  public void run() {
    if (!cache.isLoaded()) return;
    limiter.sweep(settings.getTwoFactorAttemptWindow() * 1000L);
    for (Player player : players.getOnlinePlayers()) {
      try {
        sendReminder(player);
      } catch (Exception e) {
        e.printStackTrace();
      }
    }
  }

  private void sendReminder(Player player) {
    if (sessions.isLogin(player.getName())) return;
    if (twoFactorState.isAwaitingTwoFactor(player.getName())) {
      player.sendMessage(messageResolver.resolve(MessageKey.TWO_FACTOR_REQUIRED_REMINDER));
    } else if (sessions.isRegister(player.getName())) {
      player.sendMessage(messageResolver.resolve(MessageKey.LOGIN_REQUEST));
    } else {
      player.sendMessage(messageResolver.resolve(MessageKey.REGISTER_REQUEST));
    }
  }
}
