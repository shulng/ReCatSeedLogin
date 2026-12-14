package cc.baka9.catseedlogin.bukkit.scheduling;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.time.Duration;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import space.arim.morepaperlib.MorePaperLib;
import space.arim.morepaperlib.scheduling.ScheduledTask;

/** {@link PluginScheduler} 的 Paper/MorePaperLib 实现，保留原有 Folia 兼容语义。 */
public final class PaperPluginScheduler implements PluginScheduler {
  private final MorePaperLib morePaperLib;
  private final boolean folia;
  private final Method teleportAsync;

  public PaperPluginScheduler(MorePaperLib morePaperLib) {
    this.morePaperLib = morePaperLib;
    this.folia = morePaperLib.scheduling().isUsingFolia();
    this.teleportAsync = initTeleportAsync(folia);
  }

  private static Method initTeleportAsync(boolean folia) {
    if (folia) {
      try {
        return Player.class.getMethod("teleportAsync", Location.class);
      } catch (NoSuchMethodException e) {
        throw new RuntimeException(e);
      }
    }
    return null;
  }

  @Override
  public void teleport(Player player, Location location) {
    if (location == null || location.getWorld() == null) return;
    if (!folia) {
      player.teleport(location);
      return;
    }
    morePaperLib
        .scheduling()
        .entitySpecificScheduler(player)
        .run(
            () -> {
              try {
                if (teleportAsync != null) {
                  teleportAsync.invoke(player, location);
                }
              } catch (IllegalAccessException | InvocationTargetException e) {
                throw new RuntimeException(e);
              }
            },
            null);
  }

  @Override
  public void updateInventory(Player player) {
    morePaperLib.scheduling().entitySpecificScheduler(player).run(player::updateInventory, null);
  }

  @Override
  public ScheduledHandle runTaskAsync(Runnable runnable) {
    return wrap(morePaperLib.scheduling().asyncScheduler().run(runnable));
  }

  @Override
  public ScheduledHandle runTaskTimer(Runnable runnable, long delay, long period) {
    return wrap(
        morePaperLib
            .scheduling()
            .globalRegionalScheduler()
            .runAtFixedRate(runnable, delay == 0 ? 1 : delay, period));
  }

  @Override
  public ScheduledHandle runTask(Runnable runnable) {
    return wrap(morePaperLib.scheduling().globalRegionalScheduler().run(runnable));
  }

  @Override
  public ScheduledHandle runTaskLater(Runnable runnable, long delay) {
    return wrap(morePaperLib.scheduling().globalRegionalScheduler().runDelayed(runnable, delay));
  }

  @Override
  public ScheduledHandle runTaskLaterAsync(Runnable runnable, long delay) {
    return wrap(
        morePaperLib
            .scheduling()
            .asyncScheduler()
            .runDelayed(runnable, Duration.ofMillis(delay * 50)));
  }

  @Override
  public ScheduledHandle runTaskTimerAsync(Runnable runnable, long delay, long period) {
    return wrap(
        morePaperLib
            .scheduling()
            .asyncScheduler()
            .runAtFixedRate(
                runnable, Duration.ofMillis(delay * 50), Duration.ofMillis(period * 50)));
  }

  private static ScheduledHandle wrap(ScheduledTask task) {
    return task::cancel;
  }
}
