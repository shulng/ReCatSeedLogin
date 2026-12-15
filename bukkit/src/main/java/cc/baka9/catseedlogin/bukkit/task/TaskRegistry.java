package cc.baka9.catseedlogin.bukkit.task;

import cc.baka9.catseedlogin.bukkit.scheduling.PluginScheduler;
import cc.baka9.catseedlogin.bukkit.scheduling.ScheduledHandle;
import java.util.ArrayList;
import java.util.List;

/** 周期任务的注册与关闭。 */
public final class TaskRegistry {
  private static final long PERIOD_TICKS = 20L * 5L;
  private final AutoKickTask autoKickTask;
  private final LoginReminderTask reminderTask;
  private final PluginScheduler scheduler;
  private final List<ScheduledHandle> scheduled = new ArrayList<>();

  public TaskRegistry(
      AutoKickTask autoKickTask, LoginReminderTask reminderTask, PluginScheduler scheduler) {
    this.autoKickTask = autoKickTask;
    this.reminderTask = reminderTask;
    this.scheduler = scheduler;
  }

  public void startAll() {
    scheduled.add(scheduler.runTaskTimer(autoKickTask, 0L, PERIOD_TICKS));
    scheduled.add(scheduler.runTaskTimer(reminderTask, 0L, PERIOD_TICKS));
  }

  public void cancelAll() {
    scheduled.forEach(ScheduledHandle::cancel);
    scheduled.clear();
  }

  public AutoKickTask autoKick() {
    return autoKickTask;
  }
}
