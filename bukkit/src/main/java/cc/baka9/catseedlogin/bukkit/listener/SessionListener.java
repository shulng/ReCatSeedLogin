package cc.baka9.catseedlogin.bukkit.listener;

import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.bukkit.location.LocationService;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.bukkit.player.PlayerSnapshot;
import cc.baka9.catseedlogin.bukkit.platform.BukkitPlatformAdapter;
import cc.baka9.catseedlogin.bukkit.scheduling.PluginScheduler;
import cc.baka9.catseedlogin.bukkit.task.AutoKickTask;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorState;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

/** 玩家进入/离开服务器时的会话与位置处理。 */
public final class SessionListener implements Listener {
  private final LoginPolicySettings settings;
  private final PlayerCache cache;
  private final LoginSessions sessions;
  private final LocationService locations;
  private final TwoFactorState twoFactorState;
  private final AutoKickTask autoKickTask;
  private final PluginScheduler scheduler;

  public SessionListener(
      LoginPolicySettings settings,
      PlayerCache cache,
      LoginSessions sessions,
      LocationService locations,
      TwoFactorState twoFactorState,
      AutoKickTask autoKickTask,
      PluginScheduler scheduler) {
    this.settings = settings;
    this.cache = cache;
    this.sessions = sessions;
    this.locations = locations;
    this.twoFactorState = twoFactorState;
    this.autoKickTask = autoKickTask;
    this.scheduler = scheduler;
  }

  @EventHandler
  public void onJoin(PlayerJoinEvent event) {
    Player player = event.getPlayer();
    PlayerSnapshot snapshot = BukkitPlatformAdapter.snapshotOf(player);
    if (twoFactorState.isRebindRequired(player.getName())) {
      player.sendMessage(MessageKey.TWO_FACTOR_REBIND_REQUIRED.get());
    }
    if (sessions.isBedrockLoginBypass(snapshot)) {
      player.sendMessage(MessageKey.BEDROCK_LOGIN_BYPASS.get());
      return;
    }
    if (sessions.isLoopbackLoginBypass(snapshot)) {
      bypass(player, MessageKey.LOOPBACK_LOGIN_BYPASS.get());
      return;
    }
    if (sessions.isLoginWithSameIpBypass(snapshot)) {
      LoginPlayer loginPlayer = cache.getIgnoreCase(player.getName());
      if (loginPlayer != null) {
        sessions.add(loginPlayer);
      }
      player.sendMessage(MessageKey.LOGIN_WITH_THE_SAME_IP.get());
      locations.teleportToLastLocation(player);
      return;
    }
    cache.refresh(player.getName());
    if (settings.isCanTpSpawnLocation()) {
      scheduler.teleport(player, locations.spawnLocation());
    }
  }

  private void bypass(Player player, String message) {
    LoginPlayer loginPlayer = cache.getIgnoreCase(player.getName());
    if (loginPlayer != null) sessions.add(loginPlayer);
    player.sendMessage(message);
    locations.teleportToLastLocation(player);
  }

  @EventHandler
  public void onQuit(PlayerQuitEvent event) {
    Player player = event.getPlayer();
    String name = player.getName();
    sessions.onPlayerQuit(name);
    if (sessions.isLogin(name)) {
      locations.saveOnQuit(player);
      scheduler.runTaskLater(() -> sessions.remove(name), settings.getReenterInterval());
    }
    autoKickTask.removePlayer(name);
  }
}
