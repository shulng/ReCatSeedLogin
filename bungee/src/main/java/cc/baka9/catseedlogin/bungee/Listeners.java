package cc.baka9.catseedlogin.bungee;

import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.proxy.ProxyLoginGate;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.config.ServerInfo;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.event.ChatEvent;
import net.md_5.bungee.api.event.PlayerDisconnectEvent;
import net.md_5.bungee.api.event.PreLoginEvent;
import net.md_5.bungee.api.event.ServerConnectEvent;
import net.md_5.bungee.api.event.ServerConnectedEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;

/** BungeeCord 事件适配层，只负责把事件翻译成 ProxyLoginGate 调用。 */
public class Listeners implements Listener {

  private final ProxyServer proxyServer;
  private final ProxyLoginGate loginGate;

  public Listeners(ProxyServer proxyServer, ProxyLoginGate loginGate) {
    this.proxyServer = proxyServer;
    this.loginGate = loginGate;
  }

  @EventHandler
  public void onChat(ChatEvent event) {
    if (!event.isProxyCommand() || !(event.getSender() instanceof ProxiedPlayer)) {
      return;
    }
    ProxiedPlayer player = (ProxiedPlayer) event.getSender();
    if (loginGate.interceptCommand(player.getName(), event.getMessage())) {
      event.setCancelled(true);
    }
  }

  @EventHandler
  public void onServerConnect(ServerConnectEvent event) {
    if (event.isCancelled()) {
      return;
    }
    if (loginGate.isLoginServer(event.getTarget().getName())) {
      return;
    }
    String playerName = event.getPlayer().getName();
    if (!loginGate.shouldRedirectToLoginServer(playerName)) {
      return;
    }
    ServerInfo loginServer = proxyServer.getServerInfo(loginGate.getLoginServerName());
    if (loginServer == null) {
      loginGate.handleMissingLoginServer(playerName);
      return;
    }
    event.setTarget(loginServer);
  }

  @EventHandler
  public void onServerConnected(ServerConnectedEvent event) {
    loginGate.handleLoginServerConnected(
        event.getPlayer().getName(), event.getServer().getInfo().getName());
  }

  @EventHandler
  public void onPlayerDisconnect(PlayerDisconnectEvent event) {
    loginGate.handleDisconnect(event.getPlayer().getName());
  }

  @EventHandler
  public void onPreLogin(PreLoginEvent event) {
    switch (loginGate.checkPreLogin(event.getConnection().getName())) {
      case DENY_ALREADY_LOGGED_IN:
        event.setCancelReason(new TextComponent(MessageKey.ALREADY_LOGGED_IN_PROXY.get()));
        event.setCancelled(true);
        break;
      case DENY_ERROR:
        event.setCancelReason(new TextComponent(MessageKey.ERROR_PLEASE_RETRY.get()));
        event.setCancelled(true);
        break;
      default:
        break;
    }
  }
}
