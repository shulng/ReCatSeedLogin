package cc.baka9.catseedlogin.bukkit.command;

import cc.baka9.catseedlogin.bukkit.application.ApplicationPlayer;
import cc.baka9.catseedlogin.bukkit.application.BukkitApplicationPlayer;
import cc.baka9.catseedlogin.bukkit.application.TwoFactorApplicationService;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import cc.baka9.catseedlogin.common.util.TabCompleteUtil;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

/** 两步验证指令入口，仅负责解析参数并委托 {@link TwoFactorApplicationService}。 */
public final class CommandTwoFactor implements CommandExecutor, TabCompleter {
  private static final List<String> SUB_COMMANDS =
      Arrays.asList("enable", "verify", "recover", "disable");

  private final TwoFactorApplicationService service;
  private final MessageResolver messageResolver;

  public CommandTwoFactor(TwoFactorApplicationService service, MessageResolver messageResolver) {
    this.service = service;
    this.messageResolver = messageResolver;
  }

  @Override
  public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
    if (!(sender instanceof Player)) {
      sender.sendMessage(messageResolver.resolve(MessageKey.TWO_FACTOR_PLAYER_ONLY));
      return true;
    }
    ApplicationPlayer player = new BukkitApplicationPlayer((Player) sender);
    if (args.length == 0) {
      player.sendMessage(messageResolver.resolve(MessageKey.TWO_FACTOR_USAGE));
      return true;
    }
    String sub = args[0].toLowerCase(Locale.ROOT);
    switch (sub) {
      case "enable":
        return service.enable(player);
      case "verify":
        if (args.length < 2) {
          player.sendMessage(messageResolver.resolve(MessageKey.TWO_FACTOR_USAGE));
          return true;
        }
        return service.verify(player, args[1]);
      case "recover":
        if (args.length < 2) {
          player.sendMessage(messageResolver.resolve(MessageKey.TWO_FACTOR_USAGE));
          return true;
        }
        return service.recover(player, args[1]);
      case "disable":
        if (args.length < 2) {
          player.sendMessage(messageResolver.resolve(MessageKey.TWO_FACTOR_USAGE));
          return true;
        }
        return service.disable(player, args[1]);
      default:
        player.sendMessage(messageResolver.resolve(MessageKey.TWO_FACTOR_USAGE));
        return true;
    }
  }

  @Override
  public List<String> onTabComplete(
      CommandSender sender, Command command, String alias, String[] args) {
    return args.length == 1
        ? TabCompleteUtil.filter(SUB_COMMANDS, args[0])
        : Collections.emptyList();
  }
}
