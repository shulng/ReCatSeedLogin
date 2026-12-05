package cc.baka9.catseedlogin.bukkit.command.admin;

import cc.baka9.catseedlogin.bukkit.Config;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import java.util.regex.Pattern;
import org.bukkit.command.CommandSender;

/** 登录前命令白名单管理子命令。 */
public final class AdminWhitelistCommand implements AdminSubCommand {

  @Override
  public boolean execute(CommandSender sender, String[] args) {
    return commandWhiteListInfo(sender, args)
        || commandWhiteListAdd(sender, args)
        || commandWhiteListDel(sender, args);
  }

  private boolean commandWhiteListInfo(CommandSender sender, String[] args) {
    if (args.length == 0 || !args[0].equalsIgnoreCase("commandWhiteListInfo")) return false;
    sender.sendMessage(MessageKey.ADMIN_COMMAND_WHITELIST_INFO.get());
    Config.Settings.CommandWhiteList.forEach(cmdRegex -> sender.sendMessage(cmdRegex.toString()));
    return true;
  }

  private boolean commandWhiteListAdd(CommandSender sender, String[] args) {
    if (args.length < 2 || !args[0].equalsIgnoreCase("commandWhiteListAdd")) return false;
    String regex = joinArgs(args, 1);
    Pattern pattern = Pattern.compile(regex);
    if (containsRegex(regex)) {
      sender.sendMessage(MessageKey.ADMIN_COMMAND_WHITELIST_ALREADY_EXISTS.get(regex));
    } else {
      Config.Settings.CommandWhiteList.add(pattern);
      Config.Settings.save();
      sender.sendMessage(MessageKey.ADMIN_COMMAND_WHITELIST_ADDED.get(regex));
    }
    return true;
  }

  private boolean commandWhiteListDel(CommandSender sender, String[] args) {
    if (args.length < 2 || !args[0].equalsIgnoreCase("commandWhiteListDel")) return false;
    String regex = joinArgs(args, 1);
    if (containsRegex(regex)) {
      removeRegex(regex);
      Config.Settings.save();
      sender.sendMessage(MessageKey.ADMIN_COMMAND_WHITELIST_REMOVED.get(regex));
    } else {
      sender.sendMessage(MessageKey.ADMIN_COMMAND_WHITELIST_NOT_EXISTS.get(regex));
    }
    return true;
  }

  private static String joinArgs(String[] args, int from) {
    String[] cmd = new String[args.length - from];
    System.arraycopy(args, from, cmd, 0, cmd.length);
    return String.join(" ", cmd);
  }

  private static boolean containsRegex(String regex) {
    return Config.Settings.CommandWhiteList.stream()
        .anyMatch(pattern -> pattern.toString().equals(regex));
  }

  private static void removeRegex(String regex) {
    Config.Settings.CommandWhiteList.removeIf(pattern -> pattern.toString().equals(regex));
  }
}
