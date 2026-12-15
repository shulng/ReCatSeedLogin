package cc.baka9.catseedlogin.bukkit.command.admin;

import cc.baka9.catseedlogin.bukkit.application.AdminPlayerApplicationService;
import org.bukkit.command.CommandSender;

/** 玩家管理子命令：删除玩家、重置密码、强制关闭两步验证。 */
public final class AdminPlayerCommand implements AdminSubCommand {
  private final AdminPlayerApplicationService service;

  public AdminPlayerCommand(AdminPlayerApplicationService service) {
    this.service = service;
  }

  @Override
  public boolean execute(CommandSender sender, String[] args) {
    if (args.length >= 2 && args[0].equalsIgnoreCase("delplayer")) {
      return service.delPlayer(sender::sendMessage, args[1]);
    }
    if (args.length >= 2 && args[0].equalsIgnoreCase("2fadisable")) {
      return service.twoFactorDisable(sender::sendMessage, args[1]);
    }
    if (args.length >= 3 && args[0].equalsIgnoreCase("setpwd")) {
      return service.setPwd(sender::sendMessage, args[1], args[2]);
    }
    return false;
  }
}
