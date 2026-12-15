package cc.baka9.catseedlogin.bukkit.command;

import cc.baka9.catseedlogin.bukkit.application.BukkitApplicationPlayer;
import cc.baka9.catseedlogin.bukkit.application.RegisterApplicationService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** 注册指令：参数校验后交给注册用例。 */
public final class CommandRegister implements CommandExecutor {
  private final RegisterApplicationService service;

  public CommandRegister(RegisterApplicationService service) {
    this.service = service;
  }

  @Override
  public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
    if (args.length != 2 || !(sender instanceof Player)) {
      return false;
    }
    return service.register(new BukkitApplicationPlayer((Player) sender), args[0], args[1]);
  }
}
