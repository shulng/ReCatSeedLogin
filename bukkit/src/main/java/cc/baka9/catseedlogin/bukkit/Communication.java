package cc.baka9.catseedlogin.bukkit;

import cc.baka9.catseedlogin.bukkit.config.ProxySettings;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.bukkit.platform.PlayerDirectory;
import cc.baka9.catseedlogin.bukkit.scheduling.PluginScheduler;
import cc.baka9.catseedlogin.common.communication.BaseCommunication;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.util.CommunicationAuth;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.logging.Logger;
import org.bukkit.entity.Player;

/** 与 BungeeCord/Velocity 端通信的 Socket 服务。 */
public final class Communication extends BaseCommunication {
  private final ProxySettings settings;
  private final PlayerCache cache;
  private final LoginSessions sessions;
  private final PluginScheduler scheduler;
  private final Logger logger;
  private final PlayerDirectory players;
  private volatile ServerSocket serverSocket;

  /** false 表示已请求停止；用于阻止 stop 之后才执行的 start 任务重新绑定端口。 */
  private volatile boolean enabled = true;

  public Communication(
      ProxySettings settings,
      PlayerCache cache,
      LoginSessions sessions,
      PluginScheduler scheduler,
      Logger logger,
      PlayerDirectory players) {
    this.settings = settings;
    this.cache = cache;
    this.sessions = sessions;
    this.scheduler = scheduler;
    this.logger = logger;
    this.players = players;
  }

  public void startAsync() {
    enabled = true;
    scheduler.runTaskAsync(this::start);
  }

  public void start() {
    ServerSocket socket;
    synchronized (this) {
      if (!enabled) return;
      if (serverSocket != null && !serverSocket.isClosed()) return;
      try {
        socket = new ServerSocket(settings.getProxyPort(), 50);
        serverSocket = socket;
      } catch (IOException e) {
        logger.warning("无法启动Socket服务器: " + e.getMessage());
        e.printStackTrace();
        return;
      }
    }
    try {
      while (!socket.isClosed()) {
        acceptAndHandle(socket);
      }
    } finally {
      synchronized (this) {
        if (serverSocket == socket) {
          serverSocket = null;
        }
      }
    }
  }

  private void acceptAndHandle(ServerSocket server) {
    try (Socket socket = server.accept()) {
      handleRequest(socket);
    } catch (IOException e) {
      if (!server.isClosed()) {
        logger.warning("Socket连接处理异常: " + e.getMessage());
      }
    }
  }

  private void handleRequest(Socket socket) throws IOException {
    try (BufferedReader reader =
            new BufferedReader(new InputStreamReader(socket.getInputStream()));
        OutputStream outputStream = socket.getOutputStream()) {
      String requestType = reader.readLine();
      if (requestType == null) return;
      String playerName = reader.readLine();
      if ("Connect".equals(requestType)) {
        handleConnectRequest(outputStream, playerName);
      } else if ("KeepLoggedIn".equals(requestType)) {
        String time = reader.readLine();
        String sign = reader.readLine();
        handleKeepLoggedInRequest(playerName, time, sign);
      }
    }
  }

  private void handleKeepLoggedInRequest(String playerName, String time, String sign) {
    if (playerName == null || time == null || sign == null) return;
    String expectedSign =
        CommunicationAuth.encryption(settings.getProxyAuthKey(), playerName, time);
    if (!sign.equals(expectedSign)) return;
    scheduler.runTask(() -> {
      LoginPlayer loginPlayer = cache.getIgnoreCase(playerName);
      if (loginPlayer == null) return;
      sessions.add(loginPlayer);
      Player player = players.getPlayerExact(playerName);
      if (player != null) scheduler.updateInventory(player);
    });
  }

  private void handleConnectRequest(OutputStream outputStream, String playerName) {
    boolean result = sessions.isLogin(playerName);
    try {
      outputStream.write(result ? 1 : 0);
      outputStream.flush();
    } catch (IOException e) {
      e.printStackTrace();
    }
  }

  public void stop() {
    ServerSocket socket;
    synchronized (this) {
      enabled = false;
      socket = serverSocket;
      serverSocket = null;
    }
    if (socket != null && !socket.isClosed()) {
      try {
        socket.close();
      } catch (IOException e) {
        e.printStackTrace();
      }
    }
  }

  public void stopAsync() {
    enabled = false;
    scheduler.runTaskAsync(this::stop);
  }

  @Override
  protected String getProxyHost() {
    return settings.getProxyHost();
  }

  @Override
  protected int getProxyPort() {
    return settings.getProxyPort();
  }

  @Override
  protected String getAuthKey() {
    return settings.getProxyAuthKey();
  }

  @Override
  protected void logError(String message, Exception e) {
    logger.severe(message);
    e.printStackTrace();
  }

  @Override
  protected void logWarning(String message) {
    logger.warning(message);
  }
}
