package cc.baka9.catseedlogin.bukkit.command;

import cc.baka9.catseedlogin.bukkit.Cache;
import cc.baka9.catseedlogin.bukkit.Config;
import cc.baka9.catseedlogin.bukkit.command.admin.AdminPlayerCommand;
import cc.baka9.catseedlogin.bukkit.command.admin.AdminReloadCommand;
import cc.baka9.catseedlogin.bukkit.command.admin.AdminSettingsCommand;
import cc.baka9.catseedlogin.bukkit.command.admin.AdminSubCommand;
import cc.baka9.catseedlogin.bukkit.command.admin.AdminWhitelistCommand;
import cc.baka9.catseedlogin.common.util.TabCompleteUtil;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

/** 管理命令入口：只负责子命令分发与 TAB 补全，具体设置项由 {@code admin} 包中的处理器实现。 */
public class CommandCatSeedLogin implements CommandExecutor, TabCompleter {

  public static final String PERMISSION = "catseedlogin.command.catseedlogin";

  /** 所有管理子命令，执行分发与 TAB 补全共用同一份数据源。 */
  public static final List<String> SUB_COMMANDS =
      Collections.unmodifiableList(
          Arrays.asList(
              "reload",
              "setPwd",
              "delPlayer",
              "setIpCountLimit",
              "setIpRegCountLimit",
              "setIdLength",
              "setReenterInterval",
              "setAutoKick",
              "setSpawnLocation",
              "limitChineseID",
              "bedrockLoginBypass",
              "LoginwiththesameIP",
              "beforeLoginNoDamage",
              "afterLoginBack",
              "canTpSpawnLocation",
              "deathStateQuitRecordLocation",
              "commandWhiteListInfo",
              "commandWhiteListAdd",
              "commandWhiteListDel",
              "loopbackLoginBypass",
              "beforeLoginAllowChat",
              "blindingBeforeLogin",
              "2faDisable"));

  private static final List<AdminSubCommand> HANDLERS =
      Collections.unmodifiableList(
          Arrays.asList(
              new AdminReloadCommand(),
              new AdminPlayerCommand(),
              new AdminSettingsCommand(),
              new AdminWhitelistCommand()));

  @Override
  public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
    for (AdminSubCommand handler : HANDLERS) {
      if (handler.execute(sender, args)) {
        return true;
      }
    }
    return false;
  }

  @Override
  public List<String> onTabComplete(
      CommandSender sender, Command command, String alias, String[] args) {
    if (!sender.hasPermission(PERMISSION)) {
      return Collections.emptyList();
    }
    if (args.length == 1) {
      return TabCompleteUtil.filter(SUB_COMMANDS, args[0]);
    }
    if (args.length == 2) {
      String sub = args[0].toLowerCase();
      if ("delplayer".equals(sub) || "setpwd".equals(sub) || "2fadisable".equals(sub)) {
        return TabCompleteUtil.filter(registeredAndOnlinePlayerNames(), args[1]);
      }
      if ("commandwhitelistdel".equals(sub)) {
        return TabCompleteUtil.filter(commandWhiteListRegexes(), args[1]);
      }
    }
    return Collections.emptyList();
  }

  /** 在线玩家名优先，其后补充数据库中已注册的玩家名。 */
  private static List<String> registeredAndOnlinePlayerNames() {
    Set<String> names = new LinkedHashSet<>();
    Bukkit.getOnlinePlayers().forEach(p -> names.add(p.getName()));
    if (Cache.isLoaded) {
      Cache.getAllLoginPlayer()
          .forEach(
              lp -> {
                if (lp != null && lp.getName() != null) {
                  names.add(lp.getName());
                }
              });
    }
    return new ArrayList<>(names);
  }

  private static List<String> commandWhiteListRegexes() {
    List<Pattern> whiteList = Config.Settings.CommandWhiteList;
    if (whiteList == null || whiteList.isEmpty()) {
      return Collections.emptyList();
    }
    return whiteList.stream().map(Pattern::toString).collect(Collectors.toList());
  }
}
