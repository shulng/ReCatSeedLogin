package cc.baka9.catseedlogin.bukkit.module;

import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.bukkit.email.EmailCodeStore;
import cc.baka9.catseedlogin.bukkit.location.LocationService;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.platform.EventPublisher;
import cc.baka9.catseedlogin.bukkit.platform.PlayerDirectory;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorState;
import java.util.List;
import java.util.logging.Logger;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;

/** 注册拆分后的监听器，并在关闭时保存在线玩家位置、清理内存状态。 */
public final class ListenerModule implements BukkitModule {
  private final List<Listener> listeners;
  private final LoginPolicySettings settings;
  private final LoginSessions sessions;
  private final LocationService locations;
  private final TwoFactorState twoFactorState;
  private final EmailCodeStore emailCodes;
  private final EventPublisher events;
  private final PlayerDirectory players;
  private final Logger logger;

  public ListenerModule(
      List<Listener> listeners,
      LoginPolicySettings settings,
      LoginSessions sessions,
      LocationService locations,
      TwoFactorState twoFactorState,
      EmailCodeStore emailCodes,
      EventPublisher events,
      PlayerDirectory players,
      Logger logger) {
    this.listeners = listeners;
    this.settings = settings;
    this.sessions = sessions;
    this.locations = locations;
    this.twoFactorState = twoFactorState;
    this.emailCodes = emailCodes;
    this.events = events;
    this.players = players;
    this.logger = logger;
  }

  @Override
  public void enable() {
    for (Listener listener : listeners) {
      events.registerEvents(listener);
    }
  }

  @Override
  public void disable() {
    for (Listener listener : listeners) events.unregisterAll(listener);
    twoFactorState.clear();
    emailCodes.clear();
    for (Player player : players.getOnlinePlayers()) {
      if (sessions.isLogin(player.getName())
          && (!player.isDead() || settings.isDeathStateQuitRecordLocation())) {
        try {
          locations.saveSync(player);
        } catch (Exception e) {
          logger.warning("保存玩家离线位置失败: " + player.getName());
        }
      }
    }
  }
}
