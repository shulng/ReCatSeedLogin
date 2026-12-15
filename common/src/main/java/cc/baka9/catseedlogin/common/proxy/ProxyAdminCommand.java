package cc.baka9.catseedlogin.common.proxy;

import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import cc.baka9.catseedlogin.common.util.TabCompleteUtil;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;

/** 代理端管理命令核心，Bungee 与 Velocity 统一提供 reload / status / list 三个子命令。 */
public final class ProxyAdminCommand {

  /** 管理命令所需权限节点，两个平台保持一致。 */
  public static final String PERMISSION = "catseedlogin.admin";

  /** 全部子命令，命令分发与 TAB 补全共用同一份数据。 */
  public static final List<String> SUB_COMMANDS =
      Collections.unmodifiableList(Arrays.asList("reload", "status", "list"));

  private final String commandLabel;
  private final LoginSessionRegistry sessions;
  private final ProxyPlatform platform;
  private final Supplier<ProxyConfiguration> configuration;
  private final Runnable reloadAction;
  private final MessageResolver messageResolver;

  public ProxyAdminCommand(
      String commandLabel,
      LoginSessionRegistry sessions,
      ProxyPlatform platform,
      Supplier<ProxyConfiguration> configuration,
      Runnable reloadAction,
      MessageResolver messageResolver) {
    this.commandLabel = commandLabel;
    this.sessions = sessions;
    this.platform = platform;
    this.configuration = configuration;
    this.reloadAction = reloadAction;
    this.messageResolver = messageResolver;
  }

  /** 执行子命令；参数为空或未知子命令时输出用法。 */
  public void execute(String[] args, ProxyCommandOutput output) {
    if (args == null || args.length == 0) {
      sendUsage(output);
      return;
    }
    switch (args[0].toLowerCase(Locale.ROOT)) {
      case "reload":
        reload(output);
        break;
      case "status":
        sendStatus(output);
        break;
      case "list":
        sendList(output);
        break;
      default:
        sendUsage(output);
        break;
    }
  }

  /** TAB 补全候选，只补全第一个参数。 */
  public List<String> complete(String[] args) {
    if (args == null || args.length > 1) {
      return Collections.emptyList();
    }
    return TabCompleteUtil.filter(SUB_COMMANDS, TabCompleteUtil.lastArg(args));
  }

  private void sendUsage(ProxyCommandOutput output) {
    output.send(messageResolver.resolve(MessageKey.ADMIN_COMMAND_USAGE, commandLabel));
  }

  private void reload(ProxyCommandOutput output) {
    try {
      reloadAction.run();
      output.send(messageResolver.resolve(MessageKey.CONFIG_RELOADED));
    } catch (Exception e) {
      output.send(messageResolver.resolve(MessageKey.INTERNAL_ERROR));
      platform.error("Failed to reload proxy configuration", e);
    }
  }

  private void sendStatus(ProxyCommandOutput output) {
    ProxyConfiguration snapshot = configuration.get();
    String loginServerName = snapshot.getLoginServerName();
    output.send(messageResolver.resolve(MessageKey.ADMIN_STATUS_HEADER));
    output.send(
        messageResolver.resolve(MessageKey.ADMIN_STATUS_ADDRESS, snapshot.getProxyAddress()));
    output.send(messageResolver.resolve(MessageKey.ADMIN_STATUS_LOGIN_SERVER, loginServerName));
    output.send(
        platform.isServerOnline(loginServerName)
            ? messageResolver.resolve(MessageKey.ADMIN_STATUS_LOGIN_SERVER_ONLINE)
            : messageResolver.resolve(MessageKey.ADMIN_STATUS_LOGIN_SERVER_OFFLINE));
  }

  private void sendList(ProxyCommandOutput output) {
    Set<String> names = sessions.snapshot();
    output.send(messageResolver.resolve(MessageKey.ADMIN_LIST_HEADER, names.size()));
    if (names.isEmpty()) {
      output.send(messageResolver.resolve(MessageKey.ADMIN_LIST_EMPTY));
      return;
    }
    for (String name : names) {
      if (platform.isOnline(name)) {
        output.send(messageResolver.resolve(MessageKey.ADMIN_LIST_ENTRY, name));
      } else {
        output.send(messageResolver.resolve(MessageKey.ADMIN_LIST_ENTRY_OFFLINE, name));
      }
    }
  }
}
