package cc.baka9.catseedlogin.bukkit.module;

import java.util.List;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

/** 把组合根构造好的指令绑定到 plugin.yml 中的指令名。 */
public final class CommandModule implements BukkitModule {
  private final JavaPlugin plugin;
  private final List<CommandRegistration> registrations;

  public CommandModule(JavaPlugin plugin, List<CommandRegistration> registrations) {
    this.plugin = plugin;
    this.registrations = registrations;
  }

  @Override
  public void enable() {
    for (CommandRegistration registration : registrations) {
      PluginCommand command = plugin.getServer().getPluginCommand(registration.name());
      if (command != null) {
        command.setExecutor(registration.executor());
        command.setTabCompleter(registration.completer());
      }
    }
  }
}
