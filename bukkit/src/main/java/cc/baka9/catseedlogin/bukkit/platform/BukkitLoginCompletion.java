package cc.baka9.catseedlogin.bukkit.platform;

import cc.baka9.catseedlogin.bukkit.event.CatSeedPlayerLoginEvent;
import cc.baka9.catseedlogin.bukkit.location.LocationService;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.player.PlayerIpHistory;
import cc.baka9.catseedlogin.bukkit.player.PlayerSnapshot;
import cc.baka9.catseedlogin.bukkit.scheduling.PluginScheduler;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import org.bukkit.entity.Player;

/** 完成登录会话并把相关事件与动作作用到发起登录的 Bukkit 玩家。 */
public final class BukkitLoginCompletion {
  private final LoginSessions sessions;
  private final EventPublisher events;
  private final PluginScheduler scheduler;
  private final PlayerIpHistory ipHistory;
  private final LocationService locations;
  private final MessageResolver messageResolver;

  public BukkitLoginCompletion(
      LoginSessions sessions,
      EventPublisher events,
      PluginScheduler scheduler,
      PlayerIpHistory ipHistory,
      LocationService locations,
      MessageResolver messageResolver) {
    this.sessions = sessions;
    this.events = events;
    this.scheduler = scheduler;
    this.ipHistory = ipHistory;
    this.locations = locations;
    this.messageResolver = messageResolver;
  }

  public void completeLogin(Player player, LoginPlayer account) {
    PlayerSnapshot snapshot = BukkitPlatformAdapter.snapshotOf(player);
    sessions.add(account);
    events.callEvent(
        new CatSeedPlayerLoginEvent(
            player, account.getEmail(), CatSeedPlayerLoginEvent.Result.SUCCESS));
    player.sendMessage(messageResolver.resolve(MessageKey.LOGIN_SUCCESS));
    scheduler.updateInventory(player);
    ipHistory.record(snapshot, account);
    locations.restoreAfterLogin(player);
  }

  /** 注册已创建会话，只需沿用相同的 IP 历史记录规则。 */
  public void recordCurrentIp(Player player, LoginPlayer account) {
    ipHistory.record(BukkitPlatformAdapter.snapshotOf(player), account);
  }
}
