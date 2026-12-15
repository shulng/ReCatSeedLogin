package cc.baka9.catseedlogin.bukkit.command.admin;

import cc.baka9.catseedlogin.bukkit.application.AdminReloadApplicationService;
import org.bukkit.command.CommandSender;

/** 重载配置并重建数据库连接与代理通信。 */
public final class AdminReloadCommand implements AdminSubCommand {
  private final AdminReloadApplicationService service;

  public AdminReloadCommand(AdminReloadApplicationService service) {
    this.service = service;
  }

  @Override
  public boolean execute(CommandSender sender, String[] args) {
    if (args.length == 0 || !args[0].equalsIgnoreCase("reload")) {
      return false;
    }
    return service.reload(sender::sendMessage);
  }
}
