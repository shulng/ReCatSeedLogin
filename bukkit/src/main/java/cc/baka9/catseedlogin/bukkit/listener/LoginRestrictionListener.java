package cc.baka9.catseedlogin.bukkit.listener;

import static cc.baka9.catseedlogin.bukkit.player.LoginRestrictionPolicy.*;

import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.scheduling.PluginScheduler;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerCommandPreprocessEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerGameModeChangeEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent;

/** 未登录玩家的一切交互限制。事件方法只负责取参数、调用策略、落取消/传送动作。 */
public final class LoginRestrictionListener implements Listener {
  private final LoginPolicySettings settings;
  private final LoginSessions sessions;
  private final PluginScheduler scheduler;

  public LoginRestrictionListener(
      LoginPolicySettings settings, LoginSessions sessions, PluginScheduler scheduler) {
    this.settings = settings;
    this.sessions = sessions;
    this.scheduler = scheduler;
  }

  private boolean isCraftPlayer(Player player) {
    return player
        .getClass()
        .getName()
        .matches("org\\.bukkit\\.craftbukkit.*?\\.entity\\.CraftPlayer");
  }

  private boolean restricted(Player player) {
    return shouldRestrict(isCraftPlayer(player), sessions.isLogin(player.getName()));
  }

  @EventHandler
  public void onCommand(PlayerCommandPreprocessEvent event) {
    Player player = event.getPlayer();
    if (shouldCancelCommand(isCraftPlayer(player), sessions.isLogin(player.getName()),
        event.getMessage(), settings)) event.setCancelled(true);
  }

  @EventHandler
  public void onChat(AsyncPlayerChatEvent event) {
    Player player = event.getPlayer();
    if (shouldCancelChat(isCraftPlayer(player), sessions.isLogin(player.getName()), settings))
      event.setCancelled(true);
  }

  @EventHandler
  public void onInteract(PlayerInteractEvent event) {
    if (restricted(event.getPlayer())) event.setCancelled(true);
  }

  // 物品栏两处沿用 shouldCancelInventory 的历史判据：只按登录态，不套 CraftPlayer 过滤。
  @EventHandler
  public void onInventoryOpen(InventoryOpenEvent event) {
    if (!(event.getPlayer() instanceof Player)) return;
    Player player = (Player) event.getPlayer();
    if (shouldCancelInventory(isCraftPlayer(player), sessions.isLogin(player.getName())))
      event.setCancelled(true);
  }

  @EventHandler
  public void onInventoryClick(InventoryClickEvent event) {
    if (!(event.getWhoClicked() instanceof Player)) return;
    Player player = (Player) event.getWhoClicked();
    if (shouldCancelInventory(isCraftPlayer(player), sessions.isLogin(player.getName())))
      event.setCancelled(true);
  }

  @EventHandler
  public void onAttack(EntityDamageByEntityEvent event) {
    if (!(event.getDamager() instanceof Player)) return;
    if (restricted((Player) event.getDamager())) event.setCancelled(true);
  }

  @EventHandler
  public void onDamaged(EntityDamageEvent event) {
    Entity entity = event.getEntity();
    if (entity instanceof Player) {
      Player player = (Player) entity;
      if (shouldCancelDamage(isCraftPlayer(player), sessions.isLogin(player.getName()), settings))
        event.setCancelled(true);
    }
  }

  @EventHandler
  public void onTeleport(PlayerTeleportEvent event) {
    Player player = event.getPlayer();
    Location to = event.getTo();
    if (to == null) return;
    if (shouldCancelTeleport(isCraftPlayer(player), sessions.isLogin(player.getName()), settings,
        to.equals(settings.getSpawnLocation()))) event.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.LOWEST)
  public void onGameModeChange(PlayerGameModeChangeEvent event) {
    if (restricted(event.getPlayer())) event.setCancelled(true);
  }

  @EventHandler
  public void onDropItem(PlayerDropItemEvent event) {
    if (restricted(event.getPlayer())) event.setCancelled(true);
  }

  @EventHandler
  public void onPickupItem(EntityPickupItemEvent event) {
    if (!(event.getEntity() instanceof Player)) return;
    if (restricted((Player) event.getEntity())) event.setCancelled(true);
  }

  @EventHandler
  public void onMove(PlayerMoveEvent event) {
    Player player = event.getPlayer();
    boolean isCraft = isCraftPlayer(player);
    boolean loggedIn = sessions.isLogin(player.getName());
    if (!shouldRestrict(isCraft, loggedIn)) return;
    Location from = event.getFrom();
    Location to = event.getTo();
    if (to == null) {
      event.setCancelled(true);
      return;
    }
    MoveDecision decision = decideMove(isCraft, loggedIn,
        from.getBlockX(), from.getBlockZ(), from.getY(),
        to.getBlockX(), to.getBlockZ(), to.getY(), settings);
    if (decision == MoveDecision.CANCEL) {
      event.setCancelled(true);
    } else if (decision == MoveDecision.TELEPORT_TO_SPAWN) {
      Location spawn = settings.getSpawnLocation();
      scheduler.teleport(player,
          spawn == null ? player.getWorld().getSpawnLocation() : spawn);
    }
  }
}
