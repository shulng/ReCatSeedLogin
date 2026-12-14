package cc.baka9.catseedlogin.common.proxy;

import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.util.TabCompleteUtil;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** 代理端管理命令核心，Bungee 与 Velocity 统一提供 reload / status / list 三个子命令。 */
public final class ProxyAdminCommand {

  /** 管理命令所需权限节点，两个平台保持一致。 */
  public static final String PERMISSION = "catseedlogin.admin";

  /** 全部子命令，命令分发与 TAB 补全共用同一份数据。 */
  public static final List<String> SUB_COMMANDS =
      Collections.unmodifiableList(Arrays.asList("reload", "status", "list"));

  /** 平台相关的状态查询抽象。 */
  public interface StatusView {

    /** 代理端与后端通信使用的地址，形如 host:port。 */
    String getProxyAddress();

    /** 登录服务器是否已在代理端注册。 */
    boolean isLoginServerOnline();
  }

  private final String commandLabel;
  private final LoginSessionRegistry sessions;
  private final ProxySettings settings;
  private final ProxyPlayerDirectory players;
  private final StatusView statusView;
  private final Runnable reloadAction;
  private final ProxyLogger logger;

  public ProxyAdminCommand(
      String commandLabel,
      LoginSessionRegistry sessions,
      ProxySettings settings,
      ProxyPlayerDirectory players,
      StatusView statusView,
      Runnable reloadAction,
      ProxyLogger logger) {
    this.commandLabel = commandLabel;
    this.sessions = sessions;
    this.settings = settings;
    this.players = players;
    this.statusView = statusView;
    this.reloadAction = reloadAction;
    this.logger = logger;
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
    output.send(MessageKey.ADMIN_COMMAND_USAGE.get(commandLabel));
  }

  private void reload(ProxyCommandOutput output) {
    try {
      reloadAction.run();
      output.send(MessageKey.CONFIG_RELOADED.get());
    } catch (Exception e) {
      output.send(MessageKey.INTERNAL_ERROR.get());
      logger.error("Failed to reload proxy configuration", e);
    }
  }

  private void sendStatus(ProxyCommandOutput output) {
    output.send(MessageKey.ADMIN_STATUS_HEADER.get());
    output.send(MessageKey.ADMIN_STATUS_ADDRESS.get(statusView.getProxyAddress()));
    String loginServerName = settings.getLoginServerName();
    output.send(MessageKey.ADMIN_STATUS_LOGIN_SERVER.get(loginServerName));
    output.send(
        statusView.isLoginServerOnline()
            ? MessageKey.ADMIN_STATUS_LOGIN_SERVER_ONLINE.get()
            : MessageKey.ADMIN_STATUS_LOGIN_SERVER_OFFLINE.get());
  }

  private void sendList(ProxyCommandOutput output) {
    Set<String> names = sessions.snapshot();
    output.send(MessageKey.ADMIN_LIST_HEADER.get(names.size()));
    if (names.isEmpty()) {
      output.send(MessageKey.ADMIN_LIST_EMPTY.get());
      return;
    }
    for (String name : names) {
      if (players.isOnline(name)) {
        output.send(MessageKey.ADMIN_LIST_ENTRY.get(name));
      } else {
        output.send(MessageKey.ADMIN_LIST_ENTRY_OFFLINE.get(name));
      }
    }
  }
}
