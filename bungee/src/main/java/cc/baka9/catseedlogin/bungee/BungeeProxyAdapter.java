package cc.baka9.catseedlogin.bungee;

import cc.baka9.catseedlogin.bungee.config.BungeeConfigManager;
import cc.baka9.catseedlogin.common.proxy.ProxyAdminCommand;
import cc.baka9.catseedlogin.common.proxy.ProxyCommandDispatcher;
import cc.baka9.catseedlogin.common.proxy.ProxyLogger;
import cc.baka9.catseedlogin.common.proxy.ProxyPlayerDirectory;
import cc.baka9.catseedlogin.common.proxy.ProxySettings;
import java.util.List;
import java.util.logging.Level;
import java.util.regex.Pattern;
import net.md_5.bungee.api.ProxyServer;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.connection.ProxiedPlayer;

/** 把 BungeeCord 的配置与玩家 API 适配为 common 代理门禁抽象。 */
public final class BungeeProxyAdapter
    implements ProxySettings,
        ProxyPlayerDirectory,
        ProxyCommandDispatcher,
        ProxyLogger,
        ProxyAdminCommand.StatusView {

  private final PluginMain plugin;
  private final ProxyServer proxyServer;
  private final BungeeConfigManager configManager;

  public BungeeProxyAdapter(PluginMain plugin) {
    this.plugin = plugin;
    this.proxyServer = plugin.getProxy();
    this.configManager = plugin.getConfigManager();
  }

  @Override
  public String getLoginServerName() {
    return configManager.getLoginServerName();
  }

  @Override
  public List<Pattern> getCommandWhiteList() {
    return configManager.getCommandWhiteList();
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
    plugin.getLogger().log(Level.SEVERE, message, error);
  }

  @Override
  public void warn(String message) {
    plugin.getLogger().warning(message);
  }

  @Override
  public String getProxyAddress() {
    return configManager.getProxyHost() + ":" + configManager.getProxyPort();
  }

  @Override
  public boolean isLoginServerOnline() {
    return proxyServer.getServerInfo(configManager.getLoginServerName()) != null;
  }

  private ProxiedPlayer findPlayer(String playerName) {
    return playerName == null ? null : proxyServer.getPlayer(playerName);
  }
}
