package cc.baka9.catseedlogin.velocity;

import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import cc.baka9.catseedlogin.common.proxy.ProxyLoginGate;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.command.CommandExecuteEvent;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.PreLoginEvent;
import com.velocitypowered.api.event.player.PlayerChatEvent;
import com.velocitypowered.api.event.player.ServerConnectedEvent;
import com.velocitypowered.api.event.player.ServerPreConnectEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.proxy.server.RegisteredServer;
import java.util.Optional;

/** Velocity 事件适配层，只负责把事件翻译成 ProxyLoginGate 调用。 */
public class Listeners {

  private final ProxyServer proxyServer;
  private final ProxyLoginGate loginGate;
  private final MessageResolver messageResolver;

  public Listeners(
      ProxyServer proxyServer, ProxyLoginGate loginGate, MessageResolver messageResolver) {
    this.proxyServer = proxyServer;
    this.loginGate = loginGate;
    this.messageResolver = messageResolver;
  }

  @Subscribe
  public void onChat(PlayerChatEvent event) {
    String message = event.getMessage();
    if (message == null || !message.startsWith("/")) {
      return;
    }
    if (loginGate.interceptCommand(event.getPlayer().getUsername(), message)) {
      event.setResult(PlayerChatEvent.ChatResult.denied());
    }
  }

  @Subscribe
  public void onCommandExecute(CommandExecuteEvent event) {
    if (!(event.getCommandSource() instanceof Player)) {
      return;
    }
    Player player = (Player) event.getCommandSource();
    if (loginGate.interceptCommand(player.getUsername(), "/" + event.getCommand())) {
      event.setResult(CommandExecuteEvent.CommandResult.denied());
    }
  }

  @Subscribe
  public void onServerPreConnect(ServerPreConnectEvent event) {
    RegisteredServer target = event.getResult().getServer().orElse(null);
    if (target == null) {
      return;
    }
    Player player = event.getPlayer();
    loginGate.handleServerConnect(
        player.getUsername(),
        target.getServerInfo().getName(),
        loginServerName -> {
          Optional<RegisteredServer> loginServer = proxyServer.getServer(loginServerName);
          if (!loginServer.isPresent()) {
            return false;
          }
          event.setResult(ServerPreConnectEvent.ServerResult.allowed(loginServer.get()));
          return true;
        });
  }

  @Subscribe
  public void onServerConnected(ServerConnectedEvent event) {
    loginGate.handleLoginServerConnected(
        event.getPlayer().getUsername(), event.getServer().getServerInfo().getName());
  }

  @Subscribe
  public void onPlayerDisconnect(DisconnectEvent event) {
    Player player = event.getPlayer();
    if (player != null) {
      loginGate.handleDisconnect(player.getUsername());
    }
  }

  @Subscribe
  public void onPreLogin(PreLoginEvent event) {
    switch (loginGate.checkPreLogin(event.getUsername())) {
      case DENY_ALREADY_LOGGED_IN:
        event.setResult(
            PreLoginEvent.PreLoginComponentResult.denied(
                VelocityMessages.of(messageResolver.resolve(MessageKey.ALREADY_LOGGED_IN_PROXY))));
        break;
      case DENY_ERROR:
        event.setResult(
            PreLoginEvent.PreLoginComponentResult.denied(
                VelocityMessages.of(messageResolver.resolve(MessageKey.ERROR_PLEASE_RETRY))));
        break;
      default:
        break;
    }
  }
}
