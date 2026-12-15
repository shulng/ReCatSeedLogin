package cc.baka9.catseedlogin.bukkit.command;

import cc.baka9.catseedlogin.bukkit.application.BukkitApplicationPlayer;
import cc.baka9.catseedlogin.bukkit.application.LoginApplicationService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** 登录指令：参数校验后交给登录用例。 */
public final class CommandLogin implements CommandExecutor {
  private final LoginApplicationService service;

  public CommandLogin(LoginApplicationService service) {
    this.service = service;
  }

  @Override
  public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
    if (args.length == 0 || !(sender instanceof Player)) {
      return false;
    }
    return service.login(new BukkitApplicationPlayer((Player) sender), args[0]);
  }
}
