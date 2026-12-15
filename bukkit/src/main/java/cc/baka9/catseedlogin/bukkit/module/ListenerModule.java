package cc.baka9.catseedlogin.bukkit.module;

import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.bukkit.email.EmailCodeStore;
import cc.baka9.catseedlogin.bukkit.location.LocationService;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorState;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

/** 注册拆分后的监听器，并在关闭时保存在线玩家位置、清理内存状态。 */
public final class ListenerModule implements BukkitModule {
  private final JavaPlugin plugin;
  private final List<Listener> listeners;
  private final LoginPolicySettings settings;
  private final LoginSessions sessions;
  private final LocationService locations;
  private final TwoFactorState twoFactorState;
  private final EmailCodeStore emailCodes;

  public ListenerModule(
      JavaPlugin plugin,
      List<Listener> listeners,
      LoginPolicySettings settings,
      LoginSessions sessions,
      LocationService locations,
      TwoFactorState twoFactorState,
      EmailCodeStore emailCodes) {
    this.plugin = plugin;
    this.listeners = listeners;
    this.settings = settings;
    this.sessions = sessions;
    this.locations = locations;
    this.twoFactorState = twoFactorState;
    this.emailCodes = emailCodes;
  }

  @Override
  public void enable() {
    for (Listener listener : listeners) {
      plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }
  }

  @Override
  public void disable() {
    for (Listener listener : listeners) HandlerList.unregisterAll(listener);
    twoFactorState.clear();
    emailCodes.clear();
    for (Player player : plugin.getServer().getOnlinePlayers()) {
      if (sessions.isLogin(player.getName())
          && (!player.isDead() || settings.isDeathStateQuitRecordLocation())) {
        try {
          locations.saveSync(player);
        } catch (Exception e) {
          plugin.getLogger().warning("保存玩家离线位置失败: " + player.getName());
        }
      }
    }
  }
}
