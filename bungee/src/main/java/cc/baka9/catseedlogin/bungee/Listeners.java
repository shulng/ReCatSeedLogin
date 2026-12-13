package cc.baka9.catseedlogin.bungee;

import cc.baka9.catseedlogin.bungee.config.BungeeConfigManager;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.proxy.LoginSessionRegistry;
import cc.baka9.catseedlogin.common.proxy.ProxyTaskScheduler;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.connection.ProxiedPlayer;
import net.md_5.bungee.api.event.ChatEvent;
import net.md_5.bungee.api.event.PlayerDisconnectEvent;
import net.md_5.bungee.api.event.PreLoginEvent;
import net.md_5.bungee.api.event.ServerConnectEvent;
import net.md_5.bungee.api.event.ServerConnectedEvent;
import net.md_5.bungee.api.plugin.Listener;
import net.md_5.bungee.event.EventHandler;

public class Listeners implements Listener {

  private final ProxyServer proxyServer = ProxyServer.getInstance();
  private final BungeeConfigManager configManager;
  private final BungeeCommunication communication;
  private final LoginSessionRegistry sessions;
  private final ProxyTaskScheduler scheduler;

  public Listeners(
      BungeeConfigManager configManager,
      BungeeCommunication communication,
      LoginSessionRegistry sessions,
      ProxyTaskScheduler scheduler) {
    this.configManager = configManager;
    this.communication = communication;
    this.sessions = sessions;
    this.scheduler = scheduler;
  }

  @EventHandler
  public void onChat(ChatEvent event) {
    if (!event.isProxyCommand() || !(event.getSender() instanceof ProxiedPlayer)) {
      return;
    }
    ProxiedPlayer player = (ProxiedPlayer) event.getSender();
    String playerName = player.getName();
    if (!sessions.contains(playerName)) {
      event.setCancelled(true);
      handleLogin(player, event.getMessage());
    }
  }

  @EventHandler
  public void onServerConnect(ServerConnectEvent event) {
    if (event.isCancelled()) {
      return;
    }
    String loginServerName = configManager.getLoginServerName();
    if (event.getTarget().getName().equals(loginServerName)) {
      return;
    }
    ProxiedPlayer player = event.getPlayer();
    String playerName = player.getName();
    if (sessions.contains(playerName)) {
      return;
    }
    try {
      if (communication.sendConnectRequest(playerName) == 1) {
        sessions.add(playerName);
      } else {
        event.setTarget(proxyServer.getServerInfo(loginServerName));
      }
    } catch (Exception e) {
      proxyServer.getLogger().severe("Error checking login status for player: " + playerName);
      e.printStackTrace();
    }
  }

  @EventHandler
  public void onServerConnected(ServerConnectedEvent event) {
    String loginServerName = configManager.getLoginServerName();
    if (!event.getServer().getInfo().getName().equals(loginServerName)) {
      return;
    }
    ProxiedPlayer player = event.getPlayer();
    if (sessions.contains(player.getName())) {
      scheduler.runAsync(() -> communication.sendKeepLoggedInRequest(player.getName()));
    }
  }

  @EventHandler
  public void onPlayerDisconnect(PlayerDisconnectEvent event) {
    try {
      sessions.remove(event.getPlayer().getName());
    } catch (Exception e) {
      proxyServer.getLogger().severe("移除玩家时出错: " + e.getMessage());
    }
  }

  @EventHandler
  public void onPreLogin(PreLoginEvent event) {
    String playerName = event.getConnection().getName();
    try {
      if (sessions.contains(playerName)
          && (communication.sendConnectRequest(playerName) == 1)) {
        event.setCancelReason(new TextComponent(MessageKey.ALREADY_LOGGED_IN_PROXY.get()));
        event.setCancelled(true);
      }
    } catch (Exception e) {
      event.setCancelReason(new TextComponent(MessageKey.ERROR_PLEASE_RETRY.get()));
      event.setCancelled(true);
    }
  }

  private void handleLogin(ProxiedPlayer player, String message) {
    String playerName = player.getName();
    scheduler.runAsync(() -> {
      if (communication.sendConnectRequest(playerName) != 1) {
        return;
      }
      sessions.add(playerName);
      if (message != null && !message.isEmpty()) {
        proxyServer.getPluginManager().dispatchCommand(player, message.substring(1));
      }
    });
  }
}
