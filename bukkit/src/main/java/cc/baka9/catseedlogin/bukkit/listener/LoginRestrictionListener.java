package cc.baka9.catseedlogin.bukkit.listener;

import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.scheduling.PluginScheduler;
import java.util.regex.Pattern;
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

/** 未登录玩家的一切交互限制。每个事件方法只做一件小事。 */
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

  private boolean isNotMinecraftPlayer(Player player) {
    return !player
        .getClass()
        .getName()
        .matches("org\\.bukkit\\.craftbukkit.*?\\.entity\\.CraftPlayer");
  }

  private boolean shouldRestrict(Player player) {
    return !isNotMinecraftPlayer(player) && !sessions.isLogin(player.getName());
  }

  @EventHandler
  public void onCommand(PlayerCommandPreprocessEvent event) {
    Player player = event.getPlayer();
    if (!shouldRestrict(player)) return;
    String input = event.getMessage().toLowerCase();
    if (isTwoFactorCommand(input)) return;
    for (Pattern regex : settings.getCommandWhiteList()) {
      if (regex.matcher(input).matches()) return;
    }
    event.setCancelled(true);
  }

  private boolean isTwoFactorCommand(String input) {
    return input.equals("/2fa")
        || input.startsWith("/2fa ")
        || input.equals("/twofa")
        || input.startsWith("/twofa ");
  }

  @EventHandler
  public void onChat(AsyncPlayerChatEvent event) {
    if (settings.isBeforeLoginAllowChat()) return;
    if (shouldRestrict(event.getPlayer())) event.setCancelled(true);
  }

  @EventHandler
  public void onInteract(PlayerInteractEvent event) {
    if (shouldRestrict(event.getPlayer())) event.setCancelled(true);
  }

  @EventHandler
  public void onInventoryOpen(InventoryOpenEvent event) {
    if (!(event.getPlayer() instanceof Player)) return;
    if (!sessions.isLogin(event.getPlayer().getName())) event.setCancelled(true);
  }

  @EventHandler
  public void onInventoryClick(InventoryClickEvent event) {
    if (!(event.getWhoClicked() instanceof Player)) return;
    if (!sessions.isLogin(event.getWhoClicked().getName())) event.setCancelled(true);
  }

  @EventHandler
  public void onAttack(EntityDamageByEntityEvent event) {
    if (!(event.getDamager() instanceof Player)) return;
    if (shouldRestrict((Player) event.getDamager())) event.setCancelled(true);
  }

  @EventHandler
  public void onDamaged(EntityDamageEvent event) {
    if (!settings.isBeforeLoginNoDamage()) return;
    Entity entity = event.getEntity();
    if (entity instanceof Player && shouldRestrict((Player) entity)) {
      event.setCancelled(true);
    }
  }

  @EventHandler
  public void onTeleport(PlayerTeleportEvent event) {
    Player player = event.getPlayer();
    if (!shouldRestrict(player) || event.getTo() == null) return;
    if (settings.isCanTpSpawnLocation() && event.getTo().equals(settings.getSpawnLocation()))
      return;
    event.setCancelled(true);
  }

  @EventHandler(priority = EventPriority.LOWEST)
  public void onGameModeChange(PlayerGameModeChangeEvent event) {
    if (shouldRestrict(event.getPlayer())) event.setCancelled(true);
  }

  @EventHandler
  public void onDropItem(PlayerDropItemEvent event) {
    if (shouldRestrict(event.getPlayer())) event.setCancelled(true);
  }

  @EventHandler
  public void onPickupItem(EntityPickupItemEvent event) {
    if (!(event.getEntity() instanceof Player)) return;
    if (shouldRestrict((Player) event.getEntity())) event.setCancelled(true);
  }

  @EventHandler
  public void onMove(PlayerMoveEvent event) {
    Player player = event.getPlayer();
    if (!shouldRestrict(player)) return;
    Location from = event.getFrom();
    Location to = event.getTo();
    if (to == null) {
      event.setCancelled(true);
      return;
    }
    if (from.getBlockX() == to.getBlockX()
        && from.getBlockZ() == to.getBlockZ()
        && from.getY() - to.getY() >= 0.0D) {
      return;
    }
    if (settings.isCanTpSpawnLocation()) {
      scheduler.teleport(
          player,
          settings.getSpawnLocation() == null
              ? player.getWorld().getSpawnLocation()
              : settings.getSpawnLocation());
    } else {
      event.setCancelled(true);
    }
  }
}
