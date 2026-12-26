package cc.baka9.catseedlogin.bukkit.task;

import cc.baka9.catseedlogin.bukkit.CatScheduler;
import cc.baka9.catseedlogin.bukkit.config.Settings;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorLimiter;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorState;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import space.arim.morepaperlib.scheduling.ScheduledTask;

/** 周期任务的注册与关闭。 */
public final class TaskRegistry {
  private static final long PERIOD_TICKS = 20L * 5L;
  private final AutoKickTask autoKickTask;
  private final LoginReminderTask reminderTask;
  private final List<ScheduledTask> scheduled = new ArrayList<>();

  public TaskRegistry(AutoKickTask autoKickTask, LoginReminderTask reminderTask) {
    this.autoKickTask = autoKickTask;
    this.reminderTask = reminderTask;
  }

  public void startAll() {
    scheduled.add(CatScheduler.runTaskTimer(autoKickTask, 0L, PERIOD_TICKS));
    scheduled.add(CatScheduler.runTaskTimer(reminderTask, 0L, PERIOD_TICKS));
  }

  public void cancelAll() {
    scheduled.forEach(ScheduledTask::cancel);
    scheduled.clear();
  }

  public AutoKickTask autoKick() {
    return autoKickTask;
  }

  /** 未登录自动踢出。两步验证等待时间与普通登录超时分开计算。 */
  public static final class AutoKickTask implements Runnable {
    private final Settings settings;
    private final PlayerCache cache;
    private final LoginSessions sessions;
    private final TwoFactorState twoFactorState;
    private final Map<String, Long> joinTimes = new ConcurrentHashMap<>();

    public AutoKickTask(
        Settings settings, PlayerCache cache, LoginSessions sessions, TwoFactorState twoFactorState) {
      this.settings = settings;
      this.cache = cache;
      this.sessions = sessions;
      this.twoFactorState = twoFactorState;
    }

    @Override
    public void run() {
      int autoKick = settings.getAutoKick();
      if (!cache.isLoaded() || autoKick < 1) return;
      long now = System.currentTimeMillis();
      for (Player player : Bukkit.getOnlinePlayers()) {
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
        int pendingTimeout = settings.getTwoFactorPendingTimeout();
        long timeoutSeconds = pendingTimeout > 0 ? pendingTimeout : autoKick;
        if (now - pending.getTimestamp() > timeoutSeconds * 1000L) {
          player.kickPlayer(
              MessageKey.AUTO_KICK.get().replace("{time}", String.valueOf(timeoutSeconds)));
        }
        return;
      }
      Long first = joinTimes.putIfAbsent(name, now);
      long since = first == null ? now : first;
      if (now - since > autoKick * 1000L) {
        player.kickPlayer(MessageKey.AUTO_KICK.get().replace("{time}", String.valueOf(autoKick)));
        joinTimes.remove(name);
      }
    }

    public void removePlayer(String name) {
      joinTimes.remove(name);
    }
  }

  /** 周期性提醒未登录玩家，并清理过期的两步验证失败计数。 */
  public static final class LoginReminderTask implements Runnable {
    private final Settings settings;
    private final PlayerCache cache;
    private final LoginSessions sessions;
    private final TwoFactorState twoFactorState;
    private final TwoFactorLimiter limiter;

    public LoginReminderTask(
        Settings settings,
        PlayerCache cache,
        LoginSessions sessions,
        TwoFactorState twoFactorState,
        TwoFactorLimiter limiter) {
      this.settings = settings;
      this.cache = cache;
      this.sessions = sessions;
      this.twoFactorState = twoFactorState;
      this.limiter = limiter;
    }

    @Override
    public void run() {
      if (!cache.isLoaded()) return;
      limiter.sweep(settings.getTwoFactorAttemptWindow() * 1000L);
      for (Player player : Bukkit.getOnlinePlayers()) {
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
        player.sendMessage(MessageKey.TWO_FACTOR_REQUIRED_REMINDER.get());
      } else if (sessions.isRegister(player.getName())) {
        player.sendMessage(MessageKey.LOGIN_REQUEST.get());
      } else {
        player.sendMessage(MessageKey.REGISTER_REQUEST.get());
      }
    }
  }
}
