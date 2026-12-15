package cc.baka9.catseedlogin.bukkit.application;

import cc.baka9.catseedlogin.bukkit.config.EmailSettings;
import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.bukkit.event.CatSeedPlayerLoginEvent;
import cc.baka9.catseedlogin.bukkit.event.CatSeedPlayerRegisterEvent;
import cc.baka9.catseedlogin.bukkit.location.LocationService;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.bukkit.platform.BukkitLoginCompletion;
import cc.baka9.catseedlogin.bukkit.platform.BukkitPlatformAdapter;
import cc.baka9.catseedlogin.bukkit.platform.EventPublisher;
import cc.baka9.catseedlogin.bukkit.platform.PlayerDirectory;
import cc.baka9.catseedlogin.bukkit.protocol.ProtocolBridge;
import cc.baka9.catseedlogin.bukkit.scheduling.PluginScheduler;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorState;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorService;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.repository.AccountRepository;
import java.util.List;
import java.util.UUID;
import org.bukkit.entity.Player;

/** 组合根：用现有 Bukkit 服务实现各用例的 Port。 */
public final class BukkitApplicationGateway
    implements AdminPlayerApplicationService.Port,
        LoginApplicationService.Port,
        RegisterApplicationService.Port,
        ChangePasswordApplicationService.Port,
        BindEmailApplicationService.Port,
        ResetPasswordApplicationService.Port {
  private final LoginPolicySettings loginSettings;
  private final EmailSettings emailSettings;
  private final PlayerCache cache;
  private final LoginSessions sessions;
  private final BukkitLoginCompletion loginCompletion;
  private final TwoFactorState twoFactorState;
  private final TwoFactorService twoFactorService;
  private final AccountRepository accounts;
  private final LocationService locations;
  private final ProtocolBridge protocol;
  private final PluginScheduler scheduler;
  private final PlayerDirectory players;
  private final EventPublisher events;

  public BukkitApplicationGateway(
      LoginPolicySettings loginSettings,
      EmailSettings emailSettings,
      PlayerCache cache,
      LoginSessions sessions,
      BukkitLoginCompletion loginCompletion,
      TwoFactorState twoFactorState,
      TwoFactorService twoFactorService,
      AccountRepository accounts,
      LocationService locations,
      ProtocolBridge protocol,
      PluginScheduler scheduler,
      PlayerDirectory players,
      EventPublisher events) {
    this.loginSettings = loginSettings;
    this.emailSettings = emailSettings;
    this.cache = cache;
    this.sessions = sessions;
    this.loginCompletion = loginCompletion;
    this.twoFactorState = twoFactorState;
    this.twoFactorService = twoFactorService;
    this.accounts = accounts;
    this.locations = locations;
    this.protocol = protocol;
    this.scheduler = scheduler;
    this.players = players;
    this.events = events;
  }

  static Player unwrap(ApplicationPlayer player) {
    if (player instanceof BukkitApplicationPlayer) {
      return ((BukkitApplicationPlayer) player).getPlayer();
    }
    throw new IllegalArgumentException("Not a Bukkit player: " + player);
  }

  @Override
  public boolean isBedrockLoginBypass(ApplicationPlayer player) {
    return sessions.isBedrockLoginBypass(BukkitPlatformAdapter.snapshotOf(unwrap(player)));
  }

  @Override
  public boolean isLogin(String name) {
    return sessions.isLogin(name);
  }

  @Override
  public boolean isRegister(String name) {
    return sessions.isRegister(name);
  }

  @Override
  public LoginPlayer findCachedAccount(String name) {
    return cache.getIgnoreCase(name);
  }

  @Override
  public void completeLogin(ApplicationPlayer player, LoginPlayer loginPlayer) {
    loginCompletion.completeLogin(unwrap(player), loginPlayer);
  }

  @Override
  public void setPendingTwoFactor(LoginPlayer loginPlayer) {
    twoFactorState.setPendingLogin(loginPlayer);
  }

  @Override
  public void publishLoginFailed(ApplicationPlayer player, String email) {
    CatSeedPlayerLoginEvent event =
        new CatSeedPlayerLoginEvent(
            unwrap(player), email, CatSeedPlayerLoginEvent.Result.FAIL);
    events.callEvent(event);
  }

  @Override
  public void updateAccount(LoginPlayer loginPlayer) {
    accounts.update(loginPlayer);
  }

  @Override
  public void refreshCache(String name) {
    cache.refresh(name);
  }

  @Override
  public void runAsync(Runnable task) {
    scheduler.runTaskAsync(task);
  }

  @Override
  public void runSync(Runnable task) {
    scheduler.runTask(task);
  }

  @Override
  public boolean isCacheLoaded() {
    return cache.isLoaded();
  }

  @Override
  public int getIpRegisterCountLimit() {
    return loginSettings.getIpRegisterCountLimit();
  }

  @Override
  public List<LoginPlayer> findAccountsByIp(String ip) {
    return accounts.findByIp(ip);
  }

  @Override
  public void addAccount(LoginPlayer loginPlayer) {
    accounts.add(loginPlayer);
  }

  @Override
  public void deleteAccount(String name) {
    accounts.delete(name);
  }

  @Override
  public void addLoginSession(LoginPlayer loginPlayer) {
    sessions.add(loginPlayer);
  }

  @Override
  public void recordCurrentIp(ApplicationPlayer player, LoginPlayer loginPlayer) {
    loginCompletion.recordCurrentIp(unwrap(player), loginPlayer);
  }

  @Override
  public void fireRegisterEvent(String name) {
    CatSeedPlayerRegisterEvent event = new CatSeedPlayerRegisterEvent(players.getPlayer(name));
    events.callEvent(event);
  }

  @Override
  public void updateInventory(ApplicationPlayer player) {
    scheduler.updateInventory(unwrap(player));
  }

  @Override
  public void removeLogin(LoginPlayer loginPlayer) {
    sessions.remove(loginPlayer);
  }

  @Override
  public ApplicationPlayer findOnline(UUID uniqueId) {
    Player player = players.getPlayer(uniqueId);
    return player == null ? null : new BukkitApplicationPlayer(player);
  }

  @Override
  public ApplicationPlayer findOnline(String name) {
    Player player = players.getPlayer(name);
    return player == null ? null : new BukkitApplicationPlayer(player);
  }

  @Override
  public ApplicationPlayer findOnlineExact(String name) {
    Player player = players.getPlayerExact(name);
    return player == null ? null : new BukkitApplicationPlayer(player);
  }

  @Override
  public boolean disableTwoFactorByAdmin(String name, LoginPlayer loginPlayer) {
    return twoFactorService.disableByAdmin(name, loginPlayer);
  }

  @Override
  public void kickPlayer(ApplicationPlayer player, String message) {
    unwrap(player).kickPlayer(message);
  }

  @Override
  public void saveLocation(ApplicationPlayer player) {
    locations.saveAsync(unwrap(player));
  }

  @Override
  public boolean isCanTpSpawnLocation() {
    return loginSettings.isCanTpSpawnLocation();
  }

  @Override
  public void teleportToSpawn(ApplicationPlayer player) {
    scheduler.teleport(unwrap(player), locations.spawnLocation());
  }

  @Override
  public boolean isProtocolAvailable() {
    return protocol.isAvailable();
  }

  @Override
  public void sendBlankInventory(ApplicationPlayer player) {
    protocol.sendBlankInventory(unwrap(player));
  }

  @Override
  public boolean isEmailEnabled() {
    return emailSettings.isEmailEnabled();
  }

}
