package cc.baka9.catseedlogin.velocity;

import cc.baka9.catseedlogin.common.proxy.ProxyPlatform;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import org.slf4j.Logger;

/** 把 Velocity 的玩家、服务器及日志操作适配为共享代理端口。 */
public final class VelocityProxyAdapter implements ProxyPlatform {

  /** 进入登录服务器后等待后端注册玩家再补发 keep-alive 的延迟。 */
  private static final long KEEP_ALIVE_DELAY_MILLIS = 1000L;

  private final ProxyServer proxyServer;
  private final Logger logger;

  public VelocityProxyAdapter(ProxyServer proxyServer, Logger logger) {
    this.proxyServer = proxyServer;
    this.logger = logger;
  }

  @Override
  public long getKeepAliveDelayMillis() {
    return KEEP_ALIVE_DELAY_MILLIS;
  }

  /** Velocity 在切换事件里拿不到后端会话，直接进入登录服时要异步确认并回填。 */
  @Override
  public boolean refreshSessionOnLoginServerConnect() {
    return true;
  }

  @Override
  public boolean isOnline(String playerName) {
    return findPlayer(playerName) != null;
  }

  @Override
  public void sendMessage(String playerName, String message) {
    Player player = findPlayer(playerName);
    if (player != null) {
      player.sendMessage(VelocityMessages.of(message));
    }
  }

  @Override
  public void kick(String playerName, String reason) {
    Player player = findPlayer(playerName);
    if (player != null) {
      player.disconnect(VelocityMessages.of(reason));
    }
  }

  @Override
  public void dispatch(String playerName, String command) {
    Player player = findPlayer(playerName);
    if (player != null) {
      proxyServer.getCommandManager().executeAsync(player, command);
    }
  }

  @Override
  public void error(String message, Throwable error) {
    logger.error(message, error);
  }

  @Override
  public void warn(String message) {
    logger.warn(message);
  }

  @Override
  public boolean isServerOnline(String serverName) {
    return proxyServer.getServer(serverName).isPresent();
  }

  private Player findPlayer(String playerName) {
    return playerName == null ? null : proxyServer.getPlayer(playerName).orElse(null);
  }
}
