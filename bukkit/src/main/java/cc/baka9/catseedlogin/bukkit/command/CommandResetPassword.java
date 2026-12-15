package cc.baka9.catseedlogin.bukkit.command;

import cc.baka9.catseedlogin.bukkit.application.BukkitApplicationPlayer;
import cc.baka9.catseedlogin.bukkit.application.ResetPasswordApplicationService;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** 邮箱重置密码指令：参数校验后交给重置密码用例。 */
public final class CommandResetPassword implements CommandExecutor {
  private final ResetPasswordApplicationService service;

  public CommandResetPassword(ResetPasswordApplicationService service) {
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
