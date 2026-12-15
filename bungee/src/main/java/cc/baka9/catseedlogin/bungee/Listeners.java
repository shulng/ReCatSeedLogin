package cc.baka9.catseedlogin.bungee;

import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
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
  private final MessageResolver messageResolver;

  public Listeners(
      ProxyServer proxyServer, ProxyLoginGate loginGate, MessageResolver messageResolver) {
    this.proxyServer = proxyServer;
    this.loginGate = loginGate;
    this.messageResolver = messageResolver;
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
    String playerName = event.getPlayer().getName();
    loginGate.handleServerConnect(
        playerName,
        event.getTarget().getName(),
        loginServerName -> {
          ServerInfo loginServer = proxyServer.getServerInfo(loginServerName);
          if (loginServer == null) {
            return false;
          }
          event.setTarget(loginServer);
          return true;
        });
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
        event.setCancelReason(
            new TextComponent(messageResolver.resolve(MessageKey.ALREADY_LOGGED_IN_PROXY)));
        event.setCancelled(true);
        break;
      case DENY_ERROR:
        event.setCancelReason(
            new TextComponent(messageResolver.resolve(MessageKey.ERROR_PLEASE_RETRY)));
        event.setCancelled(true);
        break;
      default:
        break;
    }
  }
}
