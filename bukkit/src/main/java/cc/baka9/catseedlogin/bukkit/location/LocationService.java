package cc.baka9.catseedlogin.bukkit.location;

import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.bukkit.platform.WorldGateway;
import cc.baka9.catseedlogin.bukkit.scheduling.PluginScheduler;
import cc.baka9.catseedlogin.common.repository.LocationRepository;
import java.util.Optional;
import java.util.logging.Logger;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/** 玩家离线位置读写。把数据库细节与 Bukkit Location 转换集中在一处。 */
public final class LocationService {
  private final LoginPolicySettings settings;
  private final LocationRepository locations;
  private final PluginScheduler scheduler;
  private final Logger logger;
  private final LocationCodec codec;

  public LocationService(
      LoginPolicySettings settings,
      LocationRepository locations,
      PluginScheduler scheduler,
      Logger logger,
      WorldGateway worldGateway) {
    this.settings = settings;
    this.locations = locations;
    this.scheduler = scheduler;
    this.logger = logger;
    this.codec = new LocationCodec(worldGateway);
  }

  public Optional<Location> getOfflineLocation(Player player) {
    if (player == null) {
      return Optional.empty();
    }
    try {
      return Optional.ofNullable(
          codec.decode(locations.findLocation(player.getName()), logger));
    } catch (RuntimeException e) {
      logger.warning("读取离线位置失败: " + player.getName() + " - " + e.getMessage());
      return Optional.empty();
    }
  }

  public void saveAsync(Player player) {
    String location = codec.encode(player.getLocation());
    if (location == null) {
      return;
    }
    String name = player.getName();
    scheduler.runTaskAsync(() -> {
      try {
        locations.updateLocation(name, location);
      } catch (RuntimeException e) {
        logger.warning("保存离线位置失败: " + name + " - " + e.getMessage());
      }
    });
  }

  public void saveSync(Player player) {
    String location = codec.encode(player.getLocation());
    if (location != null) {
      try {
        locations.updateLocation(player.getName(), location);
      } catch (RuntimeException e) {
        logger.warning("保存离线位置失败: " + player.getName() + " - " + e.getMessage());
      }
    }
  }

  /** 退服时按配置决定是否记录位置。 */
  public void saveOnQuit(Player player) {
    if (!player.isDead() || settings.isDeathStateQuitRecordLocation()) {
      saveAsync(player);
    }
  }

  public void teleportToLastLocation(Player player) {
    locationAfterLogin(player)
        .ifPresent(
            location -> scheduler.runTaskLater(() -> scheduler.teleport(player, location), 1L));
  }

  /** 主动登录完成后，按配置提交传送。 */
  public void restoreAfterLogin(Player player) {
    locationAfterLogin(player).ifPresent(location -> scheduler.teleport(player, location));
  }

  private Optional<Location> locationAfterLogin(Player player) {
    return settings.isAfterLoginBack() && settings.isCanTpSpawnLocation()
        ? getOfflineLocation(player)
        : Optional.empty();
  }

  public Location spawnLocation() {
    Location configured = settings.getSpawnLocation();
    return configured != null ? configured : codec.defaultSpawn(logger);
  }
}
