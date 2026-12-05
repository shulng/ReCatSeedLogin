package cc.baka9.catseedlogin.bukkit.command.admin;

import org.bukkit.command.CommandSender;

/** 一个可独立匹配并执行的管理子命令。 */
public interface AdminSubCommand {

  /**
   * 尝试执行子命令。
   *
   * @return 如果本处理器匹配了 {@code args[0]} 并完成处理则返回 true；否则返回 false 交给下一个处理器。
   */
  boolean execute(CommandSender sender, String[] args);
}
