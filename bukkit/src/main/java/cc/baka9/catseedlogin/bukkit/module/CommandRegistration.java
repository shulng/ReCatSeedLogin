package cc.baka9.catseedlogin.bukkit.module;

import org.bukkit.command.CommandExecutor;
import org.bukkit.command.TabCompleter;

/** 一个 Bukkit 指令的注册描述。 */
public final class CommandRegistration {
  private final String name;
  private final CommandExecutor executor;
  private final TabCompleter completer;

  public CommandRegistration(String name, CommandExecutor executor, TabCompleter completer) {
    this.name = name;
    this.executor = executor;
    this.completer = completer;
  }

  public String name() {
    return name;
  }

  public CommandExecutor executor() {
    return executor;
  }

  public TabCompleter completer() {
    return completer;
  }
}
