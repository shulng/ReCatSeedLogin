package cc.baka9.catseedlogin.bukkit.command;

import cc.baka9.catseedlogin.bukkit.command.admin.AdminSubCommand;
import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.bukkit.platform.PlayerDirectory;
import cc.baka9.catseedlogin.common.util.TabCompleteUtil;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;

/** 管理命令入口：只负责子命令分发与 TAB 补全。 */
public class CommandCatSeedLogin implements CommandExecutor, TabCompleter {
  public static final String PERMISSION = "catseedlogin.command.catseedlogin";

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

  private final List<AdminSubCommand> handlers;
  private final LoginPolicySettings settings;
  private final PlayerCache cache;
  private final PlayerDirectory players;

  public CommandCatSeedLogin(
      List<AdminSubCommand> handlers,
      LoginPolicySettings settings,
      PlayerCache cache,
      PlayerDirectory players) {
    this.handlers = Collections.unmodifiableList(new ArrayList<>(handlers));
    this.settings = settings;
    this.cache = cache;
    this.players = players;
  }

  @Override
  public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
    for (AdminSubCommand handler : handlers) {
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

  private List<String> registeredAndOnlinePlayerNames() {
    Set<String> names = new LinkedHashSet<>();
    players.getOnlinePlayers().forEach(p -> names.add(p.getName()));
    if (cache.isLoaded()) {
      cache
          .getAll()
          .forEach(lp -> {
            if (lp != null && lp.getName() != null) {
              names.add(lp.getName());
            }
          });
    }
    return new ArrayList<>(names);
  }

  private List<String> commandWhiteListRegexes() {
    List<Pattern> whiteList = settings.getCommandWhiteList();
    if (whiteList == null || whiteList.isEmpty()) {
      return Collections.emptyList();
    }
    return whiteList.stream().map(Pattern::toString).collect(Collectors.toList());
  }
}
