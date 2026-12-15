package cc.baka9.catseedlogin.common.communication;

import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import cc.baka9.catseedlogin.common.proxy.ProxyCommunication;
import cc.baka9.catseedlogin.common.proxy.ProxyConfiguration;
import cc.baka9.catseedlogin.common.proxy.ProxyLogger;
import cc.baka9.catseedlogin.common.util.CommunicationAuth;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.net.Socket;
import java.util.function.Supplier;

/**
 * 代理端访问 Bukkit 端 Socket 服务的客户端实现。
 *
 * <p>每次请求开始时取一次快照，连接地址与签名密钥使用同一版本的配置。
 */
public final class SocketProxyCommunication implements ProxyCommunication {

  private final Supplier<ProxyConfiguration> configuration;
  private final ProxyLogger logger;
  private final MessageResolver messageResolver;

  public SocketProxyCommunication(
      Supplier<ProxyConfiguration> configuration,
      ProxyLogger logger,
      MessageResolver messageResolver) {
    this.configuration = configuration;
    this.logger = logger;
    this.messageResolver = messageResolver;
  }

  @Override
  public int sendConnectRequest(String playerName) {
    ProxyConfiguration snapshot = configuration.get();
    try (Socket socket = createSocket(snapshot);
        BufferedWriter writer = createWriter(socket)) {
      writeLine(writer, "Connect");
      writeLine(writer, playerName);
      writer.flush();
      return socket.getInputStream().read();
    } catch (IOException e) {
      logger.error("Failed to send connect request for player: " + playerName, e);
    }
    return 0;
  }

  @Override
  public void sendKeepLoggedInRequest(String playerName) {
    ProxyConfiguration snapshot = configuration.get();
    try (Socket socket = createSocket(snapshot);
        BufferedWriter writer = createWriter(socket)) {
      writeLine(writer, "KeepLoggedIn");
      writeLine(writer, playerName);
      String time = String.valueOf(System.currentTimeMillis());
      writeLine(writer, time);
      writeLine(writer, CommunicationAuth.encryption(snapshot.getAuthKey(), playerName, time));
      writer.flush();
    } catch (IOException e) {
      logger.error("Failed to send keep logged in request for player: " + playerName, e);
    }
  }

  private Socket createSocket(ProxyConfiguration snapshot) throws IOException {
    try {
      return new Socket(snapshot.getHost(), snapshot.getPort());
    } catch (IOException e) {
      logger.warn(messageResolver.resolve(MessageKey.CHECK_PROXY_CONFIG));
      throw new IOException(e);
    }
  }

  private BufferedWriter createWriter(Socket socket) throws IOException {
    return new BufferedWriter(new OutputStreamWriter(socket.getOutputStream()));
  }

  private void writeLine(BufferedWriter writer, String line) throws IOException {
    if (line == null) return;
    writer.write(line);
    writer.newLine();
  }
}
