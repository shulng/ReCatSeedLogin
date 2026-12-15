package cc.baka9.catseedlogin.bukkit.platform;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Collection;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.logging.Logger;
import org.bukkit.World;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;
import org.geysermc.floodgate.api.FloodgateApi;

/** 唯一实现：把四个平台端口转发到当前 JavaPlugin 的 Bukkit 服务。 */
public final class BukkitPlatformAdapter
    implements PlayerDirectory, EventPublisher, WorldGateway, FloodgateGateway {
  private final JavaPlugin plugin;

  public BukkitPlatformAdapter(JavaPlugin plugin) {
    this.plugin = plugin;
  }

  @Override
  public Player getPlayerExact(String name) {
    return plugin.getServer().getPlayerExact(name);
  }

  @Override
  public Player getPlayer(String name) {
    return plugin.getServer().getPlayer(name);
  }

  @Override
  public Player getPlayer(UUID uniqueId) {
    return plugin.getServer().getPlayer(uniqueId);
  }

  @Override
  public Collection<? extends Player> getOnlinePlayers() {
    return plugin.getServer().getOnlinePlayers();
  }

  @Override
  public void callEvent(Event event) {
    plugin.getServer().getPluginManager().callEvent(event);
  }

  @Override
  public void registerEvents(Listener listener) {
    plugin.getServer().getPluginManager().registerEvents(listener, plugin);
  }

  @Override
  public void unregisterAll(Listener listener) {
    HandlerList.unregisterAll(listener);
  }

  @Override
  public boolean isPluginPresent(String name) {
    return plugin.getServer().getPluginManager().getPlugin(name) != null;
  }

  @Override
  public PluginCommand getPluginCommand(String name) {
    return plugin.getServer().getPluginCommand(name);
  }

  @Override
  public void disablePlugin() {
    plugin.getServer().getPluginManager().disablePlugin(plugin);
  }

  @Override
  public World getWorld(String name) {
    return plugin.getServer().getWorld(name);
  }

  @Override
  public List<World> getWorlds() {
    return plugin.getServer().getWorlds();
  }

  @Override
  public World getDefaultWorld(Logger logger) {
    File serverProps = new File("server.properties");
    List<World> worlds = getWorlds();
    if (!serverProps.exists()) {
      return worlds.isEmpty() ? null : worlds.get(0);
    }
    try (InputStream is = new BufferedInputStream(Files.newInputStream(serverProps.toPath()))) {
      Properties props = new Properties();
      props.load(is);
      String worldName = props.getProperty("level-name");
      if (worldName != null) {
        World world = getWorld(worldName);
        if (world != null) return world;
      }
    } catch (Exception e) {
      if (logger != null) {
        logger.warning("读取 server.properties 失败: " + e.getMessage());
      }
    }
    worlds = getWorlds();
    return worlds.isEmpty() ? null : worlds.get(0);
  }

  @Override
  public boolean isAvailable() {
    return plugin.getServer().getPluginManager().getPlugin("floodgate") != null;
  }

  @Override
  public String getPlayerPrefix() {
    return FloodgateApi.getInstance().getPlayerPrefix();
  }

  @Override
  public boolean isFloodgatePlayer(UUID uniqueId) {
    return FloodgateApi.getInstance().isFloodgatePlayer(uniqueId);
  }
}
