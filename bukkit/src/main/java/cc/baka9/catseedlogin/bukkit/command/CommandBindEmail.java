package cc.baka9.catseedlogin.bukkit.command;

import cc.baka9.catseedlogin.bukkit.application.BindEmailApplicationService;
import cc.baka9.catseedlogin.bukkit.application.BukkitApplicationPlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** 绑定邮箱指令：参数校验后交给绑定邮箱用例。 */
public final class CommandBindEmail implements CommandExecutor {
  private final BindEmailApplicationService service;

  public CommandBindEmail(BindEmailApplicationService service) {
    this.service = service;
  }

  @Override
  public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
    if (args.length == 0 || !(sender instanceof Player)) {
      return false;
    }
    return service.handle(new BukkitApplicationPlayer((Player) sender), args);
  }
}
