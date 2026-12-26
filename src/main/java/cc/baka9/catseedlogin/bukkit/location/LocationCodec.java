package cc.baka9.catseedlogin.bukkit.location;

import cc.baka9.catseedlogin.bukkit.util.WorldUtil;
import java.util.logging.Logger;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;

/** 位置与数据库字符串之间的编解码。格式 world:x:y:z:yaw:pitch。 */
public final class LocationCodec {
  private LocationCodec() {}

  public static String encode(Location location) {
    if (location == null || location.getWorld() == null) {
      return null;
    }
    return String.format(
        "%s:%.2f:%.2f:%.2f:%.2f:%.2f",
        location.getWorld().getName(),
        location.getX(),
        location.getY(),
        location.getZ(),
        location.getYaw(),
        location.getPitch());
  }

  public static Location decode(String value, Logger logger) {
    if (value == null || value.trim().isEmpty()) {
      return null;
    }
    String[] parts = value.split(":");
    if (parts.length < 4) {
      return defaultSpawn(logger);
    }
    World world =
        parts[0].isEmpty() ? WorldUtil.getDefaultWorld(logger) : Bukkit.getWorld(parts[0]);
    if (world == null) {
      world = WorldUtil.getDefaultWorld(logger);
    }
    if (world == null) {
      return null;
    }
    try {
      double x = Double.parseDouble(parts[1]);
      double y = Double.parseDouble(parts[2]);
      double z = Double.parseDouble(parts[3]);
      float yaw = parts.length > 4 ? Float.parseFloat(parts[4]) : 0f;
      float pitch = parts.length > 5 ? Float.parseFloat(parts[5]) : 0f;
      return new Location(world, x, y, z, yaw, pitch);
    } catch (NumberFormatException e) {
      return defaultSpawn(logger);
    }
  }

  public static Location defaultSpawn(Logger logger) {
    World world = WorldUtil.getDefaultWorld(logger);
    if (world == null && !Bukkit.getWorlds().isEmpty()) {
      world = Bukkit.getWorlds().get(0);
    }
    return world == null ? null : world.getSpawnLocation();
  }
}
