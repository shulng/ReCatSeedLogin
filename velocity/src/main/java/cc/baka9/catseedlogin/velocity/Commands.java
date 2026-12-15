package cc.baka9.catseedlogin.velocity;

import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import cc.baka9.catseedlogin.common.proxy.ProxyAdminCommand;
import cc.baka9.catseedlogin.common.proxy.ProxyCommandOutput;
import com.velocitypowered.api.command.CommandSource;
import com.velocitypowered.api.command.SimpleCommand;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Velocity 管理命令入口，子命令逻辑全部委托给 common 的 ProxyAdminCommand。 */
public class Commands implements SimpleCommand {

  private final ProxyAdminCommand adminCommand;
  private final MessageResolver messageResolver;

  public Commands(ProxyAdminCommand adminCommand, MessageResolver messageResolver) {
    this.adminCommand = adminCommand;
    this.messageResolver = messageResolver;
  }

  @Override
  public void execute(Invocation invocation) {
    CommandSource source = invocation.source();
    if (!source.hasPermission(ProxyAdminCommand.PERMISSION)) {
      source.sendMessage(VelocityMessages.of(messageResolver.resolve(MessageKey.NO_PERMISSION)));
      return;
    }
    adminCommand.execute(invocation.arguments(), new VelocityCommandOutput(source));
  }

  @Override
  public CompletableFuture<List<String>> suggestAsync(Invocation invocation) {
    CommandSource source = invocation.source();
    if (!source.hasPermission(ProxyAdminCommand.PERMISSION)) {
      return CompletableFuture.completedFuture(Collections.emptyList());
    }
    return CompletableFuture.completedFuture(adminCommand.complete(invocation.arguments()));
  }

  /** 把 Velocity 命令发送者适配为纯文本输出。 */
  private static final class VelocityCommandOutput implements ProxyCommandOutput {
    private final CommandSource source;

    private VelocityCommandOutput(CommandSource source) {
      this.source = source;
    }

    @Override
    public void send(String message) {
      source.sendMessage(VelocityMessages.of(message));
    }
  }
}
