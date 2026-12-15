package cc.baka9.catseedlogin.bukkit.module;

import cc.baka9.catseedlogin.bukkit.platform.EventPublisher;
import java.util.List;
import org.bukkit.command.PluginCommand;

/** 把组合根构造好的指令绑定到 plugin.yml 中的指令名。 */
public final class CommandModule implements BukkitModule {
  private final List<CommandRegistration> registrations;
  private final EventPublisher events;

  public CommandModule(List<CommandRegistration> registrations, EventPublisher events) {
    this.registrations = registrations;
    this.events = events;
  }

  @Override
  public void enable() {
    for (CommandRegistration registration : registrations) {
      PluginCommand command = events.getPluginCommand(registration.name());
      if (command != null) {
        command.setExecutor(registration.executor());
        command.setTabCompleter(registration.completer());
      }
    }
  }
}
