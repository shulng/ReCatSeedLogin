package cc.baka9.catseedlogin.bukkit.scheduling;

import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * Bukkit 调度能力抽象。
 *
 * <p>隔离 MorePaperLib/Folia 的具体调度实现，业务代码只依赖本接口，便于单测与替换。
 */
public interface PluginScheduler {

  /** 在主线程/全局区域调度器上执行一次。 */
  ScheduledHandle runTask(Runnable runnable);

  /** 在异步调度器上执行一次。 */
  ScheduledHandle runTaskAsync(Runnable runnable);

  /** 延迟指定 tick 后执行一次。 */
  ScheduledHandle runTaskLater(Runnable runnable, long delay);

  /** 延迟后按固定周期执行。 */
  ScheduledHandle runTaskTimer(Runnable runnable, long delay, long period);

  /** 延迟指定 tick 后在异步调度器上执行一次。 */
  ScheduledHandle runTaskLaterAsync(Runnable runnable, long delay);

  /** 延迟后按固定周期在异步调度器上执行。 */
  ScheduledHandle runTaskTimerAsync(Runnable runnable, long delay, long period);

  /** 传送到目标位置；Folia 下通过实体调度器执行。 */
  void teleport(Player player, Location location);

  /** 刷新玩家背包；通过实体调度器保证线程安全。 */
  void updateInventory(Player player);
}
