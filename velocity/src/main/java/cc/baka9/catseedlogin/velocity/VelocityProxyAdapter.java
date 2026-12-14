package cc.baka9.catseedlogin.velocity;

import cc.baka9.catseedlogin.common.proxy.ProxyAdminCommand;
import cc.baka9.catseedlogin.common.proxy.ProxyCommandDispatcher;
import cc.baka9.catseedlogin.common.proxy.ProxyLogger;
import cc.baka9.catseedlogin.common.proxy.ProxyPlayerDirectory;
import cc.baka9.catseedlogin.common.proxy.ProxySettings;
import cc.baka9.catseedlogin.velocity.config.VelocityConfigManager;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import java.util.List;
import java.util.regex.Pattern;
import org.slf4j.Logger;

/** 把 Velocity 的配置与玩家 API 适配为 common 代理门禁抽象。 */
public final class VelocityProxyAdapter
    implements ProxySettings,
        ProxyPlayerDirectory,
        ProxyCommandDispatcher,
        ProxyLogger,
        ProxyAdminCommand.StatusView {

  /** 进入登录服务器后等待后端注册玩家再补发 keep-alive 的延迟。 */
  private static final long KEEP_ALIVE_DELAY_MILLIS = 1000L;

  private final VelocityConfigManager configManager;
  private final ProxyServer proxyServer;
  private final Logger logger;

  public VelocityProxyAdapter(PluginMain plugin) {
    this.configManager = plugin.getConfigManager();
    this.proxyServer = plugin.getProxyServer();
    this.logger = plugin.getLogger();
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
    return KEEP_ALIVE_DELAY_MILLIS;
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
  public String getProxyAddress() {
    return configManager.getProxyHost() + ":" + configManager.getProxyPort();
  }

  @Override
  public boolean isLoginServerOnline() {
    return proxyServer.getServer(configManager.getLoginServerName()).isPresent();
  }

  private Player findPlayer(String playerName) {
    return playerName == null ? null : proxyServer.getPlayer(playerName).orElse(null);
  }
}
