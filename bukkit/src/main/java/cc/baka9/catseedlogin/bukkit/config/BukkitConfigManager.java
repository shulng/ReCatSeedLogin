package cc.baka9.catseedlogin.bukkit.config;

import cc.baka9.catseedlogin.bukkit.CatSeedLogin;
import cc.baka9.catseedlogin.bukkit.platform.WorldGateway;
import cc.baka9.catseedlogin.common.config.BaseConfigManager;
import cc.baka9.catseedlogin.common.config.ConfigKeys;
import java.io.InputStream;
import org.bukkit.Location;
import org.bukkit.World;

public class BukkitConfigManager extends BaseConfigManager {

  private final CatSeedLogin plugin;
  private final WorldGateway worldGateway;

  public BukkitConfigManager(CatSeedLogin plugin, WorldGateway worldGateway) {
    super();
    this.plugin = plugin;
    this.worldGateway = worldGateway;
    initConfig(plugin.getDataFolder(), "config.yml");
  }

  @Override
  public InputStream getResource(String name) {
    return plugin.getResource(name);
  }

  public void setSpawnLocation(Location location) {
    setSpawnLocationRaw(location);
    saveConfig("config.yml");
  }

  /** 只更新内存中的出生点，供批量保存时最后统一落盘。 */
  public void setSpawnLocationRaw(Location location) {
    if (location.getWorld() == null) return;
    String locStr =
        location.getWorld().getName()
            + ":"
            + location.getX()
            + ":"
            + location.getY()
            + ":"
            + location.getZ()
            + ":"
            + location.getYaw()
            + ":"
            + location.getPitch();
    setRaw(ConfigKeys.SPAWN_LOCATION, locStr);
  }

  public Location getBukkitSpawnLocation() {
    String locStr = get(ConfigKeys.SPAWN_LOCATION);
    World defaultWorld = worldGateway.getDefaultWorld(plugin.getLogger());

    if (locStr == null || locStr.isEmpty()) {
      Location spawn = fallbackSpawn(defaultWorld);
      if (spawn != null) setSpawnLocation(spawn);
      return spawn;
    }

    String[] parts = locStr.split(":");
    if (parts.length < 6) {
      Location spawn = fallbackSpawn(defaultWorld);
      if (spawn != null) setSpawnLocation(spawn);
      return spawn;
    }

    World world = worldGateway.getWorld(parts[0]);
    if (world == null) {
      world = defaultWorld;
    }
    if (world == null) {
      if (worldGateway.getWorlds().isEmpty()) {
        return null;
      }
      world = worldGateway.getWorlds().get(0);
    }

    try {
      double x = Double.parseDouble(parts[1]);
      double y = Double.parseDouble(parts[2]);
      double z = Double.parseDouble(parts[3]);
      float yaw = Float.parseFloat(parts[4]);
      float pitch = Float.parseFloat(parts[5]);
      return new Location(world, x, y, z, yaw, pitch);
    } catch (NumberFormatException e) {
      Location spawn = world.getSpawnLocation();
      setSpawnLocation(spawn);
      return spawn;
    }
  }

  /** 提取自原版两处完全相同的 fallback 块: 优先默认世界出生点,其次第一个世界出生点,都没有则 null。 */
  private Location fallbackSpawn(World defaultWorld) {
    if (defaultWorld != null) {
      return defaultWorld.getSpawnLocation();
    }
    if (!worldGateway.getWorlds().isEmpty()) {
      return worldGateway.getWorlds().get(0).getSpawnLocation();
    }
    return null;
  }
}
