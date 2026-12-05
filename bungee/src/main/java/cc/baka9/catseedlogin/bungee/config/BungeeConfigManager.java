package cc.baka9.catseedlogin.bungee.config;

import cc.baka9.catseedlogin.common.config.BaseConfigManager;
import java.io.InputStream;
import net.md_5.bungee.api.plugin.Plugin;

public class BungeeConfigManager extends BaseConfigManager {

  private final Plugin plugin;

  public BungeeConfigManager(Plugin plugin) {
    super();
    this.plugin = plugin;
    initConfig(plugin.getDataFolder(), "config.yml");
  }

  @Override
  public InputStream getResource(String name) {
    return plugin.getResourceAsStream(name);
  }
}
