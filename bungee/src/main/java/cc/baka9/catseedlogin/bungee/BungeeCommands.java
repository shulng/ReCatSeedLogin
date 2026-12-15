package cc.baka9.catseedlogin.bungee;

import cc.baka9.catseedlogin.common.proxy.ProxyAdminCommand;
import cc.baka9.catseedlogin.common.proxy.ProxyCommandOutput;
import java.util.Collections;
import net.md_5.bungee.api.CommandSender;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.plugin.Command;
import net.md_5.bungee.api.plugin.TabExecutor;

/** BungeeCord 管理命令入口，子命令逻辑全部委托给 common 的 ProxyAdminCommand。 */
public class BungeeCommands extends Command implements TabExecutor {

  private final ProxyAdminCommand adminCommand;

  public BungeeCommands(
      String name, String permission, ProxyAdminCommand adminCommand, String... aliases) {
    super(name, permission, aliases);
    this.adminCommand = adminCommand;
  }

  @Override
  public void execute(CommandSender commandSender, String[] args) {
    adminCommand.execute(args, new BungeeCommandOutput(commandSender));
  }

  @Override
  public Iterable<String> onTabComplete(CommandSender commandSender, String[] args) {
    if (commandSender == null || !commandSender.hasPermission(getPermission())) {
      return Collections.emptyList();
    }
    return adminCommand.complete(args);
  }

  /** 把 Bungee 命令发送者适配为纯文本输出。 */
  private static final class BungeeCommandOutput implements ProxyCommandOutput {
    private final CommandSender sender;

    private BungeeCommandOutput(CommandSender sender) {
      this.sender = sender;
    }

    @Override
    public void send(String message) {
      sender.sendMessage(new TextComponent(message));
    }
  }
}
