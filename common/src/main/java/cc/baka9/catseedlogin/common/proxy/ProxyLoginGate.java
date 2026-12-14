package cc.baka9.catseedlogin.common.proxy;

import cc.baka9.catseedlogin.common.communication.BaseCommunication;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

/**
 * 代理端登录门禁核心，统一 BungeeCord 与 Velocity 的重复登录判定流程。
 *
 * <p>门禁负责会话查询、向后端服确认登录状态、登录前命令白名单、服务器切换跳转、登录服务器 keep-alive
 * 以及断线清理。平台端只负责把事件翻译成这里的调用，并把返回值应用到各自的事件对象上， 不再持有任何登录判定逻辑。
 */
public final class ProxyLoginGate {

  /** 一次登录确认的结果。 */
  public enum AuthResult {
    /** 代理端会话已存在，无需再次确认。 */
    ALREADY_LOGGED_IN,
    /** 后端服确认已登录，会话已写入。 */
    SUCCEEDED,
    /** 后端服确认未登录。 */
    REJECTED,
    /** 通信异常，无法确认登录状态。 */
    FAILED
  }

  /** 重复登录检查的结果。 */
  public enum PreLoginResult {
    /** 允许本次连接。 */
    ALLOW,
    /** 玩家已在代理端登录且后端仍确认在线，拒绝本次连接。 */
    DENY_ALREADY_LOGGED_IN,
    /** 通信异常，拒绝本次连接并提示重试。 */
    DENY_ERROR
  }

  private final LoginSessionRegistry sessions;
  private final BaseCommunication communication;
  private final ProxyTaskScheduler scheduler;
  private final ProxySettings settings;
  private final ProxyPlayerDirectory players;
  private final ProxyCommandDispatcher commands;
  private final ProxyLogger logger;

  public ProxyLoginGate(
      LoginSessionRegistry sessions,
      BaseCommunication communication,
      ProxyTaskScheduler scheduler,
      ProxySettings settings,
      ProxyPlayerDirectory players,
      ProxyCommandDispatcher commands,
      ProxyLogger logger) {
    this.sessions = sessions;
    this.communication = communication;
    this.scheduler = scheduler;
    this.settings = settings;
    this.players = players;
    this.commands = commands;
    this.logger = logger;
  }

  /** 玩家是否已经通过代理端登录门禁。 */
  public boolean isLoggedIn(String playerName) {
    return sessions.contains(playerName);
  }

  /** 登录服务器名称。 */
  public String getLoginServerName() {
    return settings.getLoginServerName();
  }

  /** 目标服务器是否为登录服务器。 */
  public boolean isLoginServer(String serverName) {
    return serverName != null && serverName.equals(settings.getLoginServerName());
  }

  /** 向后端服确认登录状态，确认成功后写入代理端会话。 */
  public AuthResult authenticate(String playerName) {
    if (sessions.contains(playerName)) {
      return AuthResult.ALREADY_LOGGED_IN;
    }
    try {
      if (communication.sendConnectRequest(playerName) == 1) {
        sessions.add(playerName);
        return AuthResult.SUCCEEDED;
      }
      return AuthResult.REJECTED;
    } catch (Exception e) {
      logger.error("Failed to check login status of player: " + playerName, e);
      return AuthResult.FAILED;
    }
  }

  /** 异步向后端服确认登录状态并回填会话，不执行任何命令。 */
  public void refreshSessionAsync(String playerName) {
    scheduler.runAsync(() -> authenticate(playerName));
  }

  /** 重复登录检查：会话存在且后端仍确认在线时拒绝本次连接。 */
  public PreLoginResult checkPreLogin(String playerName) {
    if (!sessions.contains(playerName)) {
      return PreLoginResult.ALLOW;
    }
    try {
      return communication.sendConnectRequest(playerName) == 1
          ? PreLoginResult.DENY_ALREADY_LOGGED_IN
          : PreLoginResult.ALLOW;
    } catch (Exception e) {
      logger.error("Failed to check duplicate login of player: " + playerName, e);
      return PreLoginResult.DENY_ERROR;
    }
  }

  /**
   * 服务器切换门禁：未登录玩家同步确认登录状态，后端确认未登录时改道登录服务器。
   *
   * @return true 表示调用方应把连接目标改为登录服务器
   */
  public boolean shouldRedirectToLoginServer(String playerName) {
    if (sessions.contains(playerName)) {
      return false;
    }
    return authenticate(playerName) == AuthResult.REJECTED;
  }

  /** 命令白名单匹配，参数可以带或不带前导 "/"。 */
  public boolean isCommandAllowed(String rawCommand) {
    String command = normalizeCommand(rawCommand);
    if (command.length() <= 1) {
      return false;
    }
    List<Pattern> whiteList = settings.getCommandWhiteList();
    if (whiteList == null || whiteList.isEmpty()) {
      return false;
    }
    for (Pattern pattern : whiteList) {
      if (pattern != null && pattern.matcher(command).matches()) {
        return true;
      }
    }
    return false;
  }

  /**
   * 未登录玩家的命令门禁：白名单命令直接放行，其余命令拦截并在确认登录后补发。
   *
   * @return true 表示本次事件应被取消（命令已由门禁接管）
   */
  public boolean interceptCommand(String playerName, String rawCommand) {
    if (sessions.contains(playerName)) {
      return false;
    }
    String command = normalizeCommand(rawCommand);
    if (isCommandAllowed(command)) {
      return false;
    }
    scheduler.runAsync(() -> loginAndDispatch(playerName, command));
    return true;
  }

  /** 玩家进入登录服务器后补发 keep-alive，避免后端会话过期。 */
  public void handleLoginServerConnected(String playerName, String serverName) {
    if (!isLoginServer(serverName) || !sessions.contains(playerName)) {
      return;
    }
    Runnable task = () -> sendKeepAlive(playerName);
    long delay = settings.getKeepAliveDelayMillis();
    if (delay > 0) {
      scheduler.runDelayed(task, delay, TimeUnit.MILLISECONDS);
    } else {
      scheduler.runAsync(task);
    }
  }

  /** 玩家断线时清理代理端会话。 */
  public void handleDisconnect(String playerName) {
    try {
      sessions.remove(playerName);
    } catch (Exception e) {
      logger.warn("Failed to remove logged in player: " + playerName);
    }
  }

  /** 登录服务器未注册时的兜底处理：记录配置错误并踢出玩家，避免其停留在未登录状态。 */
  public void handleMissingLoginServer(String playerName) {
    logger.warn("Login server is not registered on this proxy: " + settings.getLoginServerName());
    players.kick(playerName, MessageKey.CHECK_PROXY_CONFIG.get());
  }

  private void loginAndDispatch(String playerName, String command) {
    AuthResult result = authenticate(playerName);
    if (result == AuthResult.FAILED) {
      players.sendMessage(playerName, MessageKey.ERROR_PLEASE_RETRY.get());
      return;
    }
    if (result == AuthResult.REJECTED) {
      return;
    }
    if (!players.isOnline(playerName)) {
      return;
    }
    commands.dispatch(playerName, stripLeadingSlash(command));
  }

  private void sendKeepAlive(String playerName) {
    try {
      communication.sendKeepLoggedInRequest(playerName);
    } catch (Exception e) {
      logger.error("Failed to send keep-alive of player: " + playerName, e);
    }
  }

  private static String normalizeCommand(String rawCommand) {
    if (rawCommand == null) {
      return "";
    }
    String command = rawCommand.trim();
    if (command.isEmpty() || command.startsWith("/")) {
      return command;
    }
    return "/" + command;
  }

  private static String stripLeadingSlash(String command) {
    return command.startsWith("/") ? command.substring(1) : command;
  }
}
