package cc.baka9.catseedlogin.bukkit.task;

import cc.baka9.catseedlogin.bukkit.CatScheduler;
import java.util.ArrayList;
import java.util.List;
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
}
