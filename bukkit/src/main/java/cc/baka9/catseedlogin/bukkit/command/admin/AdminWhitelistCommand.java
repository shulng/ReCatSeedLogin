package cc.baka9.catseedlogin.bukkit.command.admin;

import cc.baka9.catseedlogin.bukkit.application.AdminWhitelistApplicationService;
import org.bukkit.command.CommandSender;

/** 登录前命令白名单管理子命令。 */
public final class AdminWhitelistCommand implements AdminSubCommand {
  private final AdminWhitelistApplicationService service;

  public AdminWhitelistCommand(AdminWhitelistApplicationService service) {
    this.service = service;
  }

  @Override
  public boolean execute(CommandSender sender, String[] args) {
    if (args.length == 0) {
      return false;
    }
    if (args[0].equalsIgnoreCase("commandWhiteListInfo")) {
      return service.info(sender::sendMessage);
    }
    if (args.length < 2) {
      return false;
    }
    if (args[0].equalsIgnoreCase("commandWhiteListAdd")) {
      return service.add(sender::sendMessage, joinArgs(args, 1));
    }
    if (args[0].equalsIgnoreCase("commandWhiteListDel")) {
      return service.delete(sender::sendMessage, joinArgs(args, 1));
    }
    return false;
  }

  private static String joinArgs(String[] args, int from) {
    String[] command = new String[args.length - from];
    System.arraycopy(args, from, command, 0, command.length);
    return String.join(" ", command);
  }
}
