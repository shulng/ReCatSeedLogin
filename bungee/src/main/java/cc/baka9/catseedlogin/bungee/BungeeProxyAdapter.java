package cc.baka9.catseedlogin.bungee;

import cc.baka9.catseedlogin.common.proxy.ProxyPlatform;
import java.util.logging.Level;
import java.util.logging.Logger;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.connection.ProxiedPlayer;

/** 把 BungeeCord 的玩家、服务器及日志操作适配为共享代理端口。 */
public final class BungeeProxyAdapter implements ProxyPlatform {

  private final ProxyServer proxyServer;
  private final Logger logger;

  public BungeeProxyAdapter(ProxyServer proxyServer, Logger logger) {
    this.proxyServer = proxyServer;
    this.logger = logger;
  }

  @Override
  public long getKeepAliveDelayMillis() {
    // BungeeCord 侧保持进入登录服务器后立即异步补发 keep-alive 的原有行为。
    return 0L;
  }

  @Override
  public boolean isOnline(String playerName) {
    return findPlayer(playerName) != null;
  }

  @Override
  public void sendMessage(String playerName, String message) {
    ProxiedPlayer player = findPlayer(playerName);
    if (player != null) {
      player.sendMessage(new TextComponent(message));
    }
  }

  @Override
  public void kick(String playerName, String reason) {
    ProxiedPlayer player = findPlayer(playerName);
    if (player != null) {
      player.disconnect(new TextComponent(reason));
    }
  }

  @Override
  public void dispatch(String playerName, String command) {
    ProxiedPlayer player = findPlayer(playerName);
    if (player != null) {
      proxyServer.getPluginManager().dispatchCommand(player, command);
    }
  }

  @Override
  public void error(String message, Throwable error) {
    logger.log(Level.SEVERE, message, error);
  }

  @Override
  public void warn(String message) {
    logger.warning(message);
  }

  @Override
  public boolean isServerOnline(String serverName) {
    return proxyServer.getServerInfo(serverName) != null;
  }

  private ProxiedPlayer findPlayer(String playerName) {
    return playerName == null ? null : proxyServer.getPlayer(playerName);
  }
}
