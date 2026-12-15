package cc.baka9.catseedlogin.bukkit.command.admin;

import cc.baka9.catseedlogin.bukkit.config.BukkitConfigManager;
import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.common.config.ConfigKeys;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import org.bukkit.command.CommandSender;

/** 登录前命令白名单管理子命令。 */
public final class AdminWhitelistCommand implements AdminSubCommand {
  private final LoginPolicySettings settings;
  private final BukkitConfigManager configManager;
  private final Runnable reloadAction;

  public AdminWhitelistCommand(
      LoginPolicySettings settings, BukkitConfigManager configManager, Runnable reloadAction) {
    this.settings = settings;
    this.configManager = configManager;
    this.reloadAction = reloadAction;
  }

  @Override
  public boolean execute(CommandSender sender, String[] args) {
    return commandWhiteListInfo(sender, args)
        || commandWhiteListAdd(sender, args)
        || commandWhiteListDel(sender, args);
  }

  private boolean commandWhiteListInfo(CommandSender sender, String[] args) {
    if (args.length == 0 || !args[0].equalsIgnoreCase("commandWhiteListInfo")) {
      return false;
    }
    sender.sendMessage(MessageKey.ADMIN_COMMAND_WHITELIST_INFO.get());
    settings.getCommandWhiteList().forEach(pattern -> sender.sendMessage(pattern.toString()));
    return true;
  }

  private boolean commandWhiteListAdd(CommandSender sender, String[] args) {
    if (args.length < 2 || !args[0].equalsIgnoreCase("commandWhiteListAdd")) {
      return false;
    }
    String regex = joinArgs(args, 1);
    Pattern.compile(regex);
    if (containsRegex(regex)) {
      sender.sendMessage(MessageKey.ADMIN_COMMAND_WHITELIST_ALREADY_EXISTS.get(regex));
    } else {
      List<String> patterns = currentPatterns();
      patterns.add(regex);
      configManager.set(ConfigKeys.BEFORE_LOGIN_COMMAND_WHITELIST, patterns);
      reloadAction.run();
      sender.sendMessage(MessageKey.ADMIN_COMMAND_WHITELIST_ADDED.get(regex));
    }
    return true;
  }

  private boolean commandWhiteListDel(CommandSender sender, String[] args) {
    if (args.length < 2 || !args[0].equalsIgnoreCase("commandWhiteListDel")) {
      return false;
    }
    String regex = joinArgs(args, 1);
    if (containsRegex(regex)) {
      List<String> patterns = currentPatterns();
      patterns.removeIf(pattern -> pattern.equals(regex));
      configManager.set(ConfigKeys.BEFORE_LOGIN_COMMAND_WHITELIST, patterns);
      reloadAction.run();
      sender.sendMessage(MessageKey.ADMIN_COMMAND_WHITELIST_REMOVED.get(regex));
    } else {
      sender.sendMessage(MessageKey.ADMIN_COMMAND_WHITELIST_NOT_EXISTS.get(regex));
    }
    return true;
  }

  private List<String> currentPatterns() {
    List<String> patterns = new ArrayList<>();
    for (Pattern pattern : settings.getCommandWhiteList()) {
      patterns.add(pattern.toString());
    }
    return patterns;
  }

  private static String joinArgs(String[] args, int from) {
    String[] command = new String[args.length - from];
    System.arraycopy(args, from, command, 0, command.length);
    return String.join(" ", command);
  }

  private boolean containsRegex(String regex) {
    return settings.getCommandWhiteList().stream()
        .anyMatch(pattern -> pattern.toString().equals(regex));
  }
}
