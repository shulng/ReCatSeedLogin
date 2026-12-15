package cc.baka9.catseedlogin.bukkit.command;

import cc.baka9.catseedlogin.bukkit.application.BukkitApplicationPlayer;
import cc.baka9.catseedlogin.bukkit.application.ChangePasswordApplicationService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** 修改密码指令：参数校验后交给修改密码用例。 */
public final class CommandChangePassword implements CommandExecutor {
  private final ChangePasswordApplicationService service;

  public CommandChangePassword(ChangePasswordApplicationService service) {
    this.service = service;
  }

  @Override
  public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
    if (args.length != 3 || !(sender instanceof Player)) {
      return false;
    }
    return service.changePassword(
        new BukkitApplicationPlayer((Player) sender), args[0], args[1], args[2]);
  }
}
