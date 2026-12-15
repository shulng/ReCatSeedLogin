package cc.baka9.catseedlogin.common.communication;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import cc.baka9.catseedlogin.common.proxy.ProxyConfiguration;
import cc.baka9.catseedlogin.common.proxy.ProxyLogger;
import cc.baka9.catseedlogin.common.util.CommunicationAuth;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/** 回环验证 SocketProxyCommunication 的线协议、签名与失败处理。 */
class SocketProxyCommunicationTest {

  private static final String AUTH_KEY = "test-auth-key";
  private static final String HOST = "127.0.0.1";
  private static final int TIMEOUT_MILLIS = 5000;
  private static final MessageResolver KEY_RESOLVER = (key, arguments) -> key.getKey();

  @Test
  void connectRequestWritesPlayerNameAndReturnsServerAnswer() throws Exception {
    try (StubServer server = StubServer.answering(1)) {
      SocketProxyCommunication communication =
          communicationFor(server.getPort(), new RecordingLogger());

      assertEquals(1, communication.sendConnectRequest("Alice"));

      assertEquals(Arrays.asList("Connect", "Alice"), server.receivedLines());
    }
  }

  @Test
  void connectRequestReturnsZeroWhenServerReportsNotLoggedIn() throws Exception {
    try (StubServer server = StubServer.answering(0)) {
      SocketProxyCommunication communication =
          communicationFor(server.getPort(), new RecordingLogger());

      assertEquals(0, communication.sendConnectRequest("Alice"));

      assertEquals(Arrays.asList("Connect", "Alice"), server.receivedLines());
    }
  }

  @Test
  void keepLoggedInRequestSendsSignedPayload() throws Exception {
    try (StubServer server = StubServer.answering(0)) {
      SocketProxyCommunication communication =
          communicationFor(server.getPort(), new RecordingLogger());

      communication.sendKeepLoggedInRequest("Alice");

      List<String> lines = server.receivedLines();
      assertEquals("KeepLoggedIn", lines.get(0));
      assertEquals("Alice", lines.get(1));
      assertTrue(lines.get(2).matches("\\d+"));
      assertEquals(CommunicationAuth.encryption(AUTH_KEY, "Alice", lines.get(2)), lines.get(3));
    }
  }

  @Test
  void eachRequestReadsExactlyOneConfigurationSnapshot() throws Exception {
    try (StubServer first = StubServer.answering(1);
        StubServer second = StubServer.answering(1)) {
      List<ProxyConfiguration> snapshots =
          Arrays.asList(configuration(first.getPort()), configuration(second.getPort()));
      AtomicInteger reads = new AtomicInteger();
      SocketProxyCommunication communication =
          new SocketProxyCommunication(
              () -> snapshots.get(reads.getAndIncrement()), new RecordingLogger(), KEY_RESOLVER);

      assertEquals(1, communication.sendConnectRequest("Alice"));
      assertEquals(1, communication.sendConnectRequest("Bob"));

      assertEquals(2, reads.get());
      assertEquals(Arrays.asList("Connect", "Alice"), first.receivedLines());
      assertEquals(Arrays.asList("Connect", "Bob"), second.receivedLines());
    }
  }

  @Test
  void unreachableProxyIsWarnedAndConnectFallsBackToNotLoggedIn() {
    RecordingLogger logger = new RecordingLogger();
    ProxyConfiguration configuration = configuration(0);
    SocketProxyCommunication communication =
        new SocketProxyCommunication(() -> configuration, logger, KEY_RESOLVER);

    assertEquals(0, communication.sendConnectRequest("Alice"));

    assertEquals(1, logger.warnings.size());
    assertEquals(MessageKey.CHECK_PROXY_CONFIG.getKey(), logger.warnings.get(0));
    assertEquals(1, logger.errors.size());
    assertEquals(
        "Failed to send connect request for player: Alice", logger.errors.get(0));
    assertTrue(logger.failures.get(0) instanceof IOException);
  }

  @Test
  void unreachableProxyDoesNotThrowForKeepLoggedIn() {
    RecordingLogger logger = new RecordingLogger();
    ProxyConfiguration configuration = configuration(0);
    SocketProxyCommunication communication =
        new SocketProxyCommunication(() -> configuration, logger, KEY_RESOLVER);

    communication.sendKeepLoggedInRequest("Alice");

    assertEquals(1, logger.warnings.size());
    assertEquals(1, logger.errors.size());
    assertEquals(
        "Failed to send keep logged in request for player: Alice", logger.errors.get(0));
  }

  private static SocketProxyCommunication communicationFor(int port, RecordingLogger logger) {
    ProxyConfiguration configuration = configuration(port);
    return new SocketProxyCommunication(() -> configuration, logger, KEY_RESOLVER);
  }

  private static ProxyConfiguration configuration(int port) {
    return new ProxyConfiguration(
        HOST, port, AUTH_KEY, "lobby", Collections.singletonList("^/login"));
  }

  private static final class RecordingLogger implements ProxyLogger {
    private final List<String> warnings = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();
    private final List<Throwable> failures = new ArrayList<>();

    @Override
    public void error(String message, Throwable error) {
      errors.add(message);
      failures.add(error);
    }

    @Override
    public void warn(String message) {
      warnings.add(message);
    }
  }

  /** 记录一次请求收到的行，并在收到 Connect 时回写一字节应答。 */
  private static final class StubServer implements AutoCloseable {
    private final ServerSocket serverSocket;
    private final FutureTask<List<String>> request;
    private final Thread thread;

    private StubServer(int answer) throws IOException {
      this.serverSocket = new ServerSocket(0, 1, InetAddress.getByName(HOST));
      this.request = new FutureTask<>(() -> serve(answer));
      this.thread = new Thread(request, "stub-socket-server");
      this.thread.setDaemon(true);
      this.thread.start();
    }

    static StubServer answering(int answer) throws IOException {
      return new StubServer(answer);
    }

    int getPort() {
      return serverSocket.getLocalPort();
    }

    List<String> receivedLines() throws Exception {
      return request.get(TIMEOUT_MILLIS, TimeUnit.MILLISECONDS);
    }

    private List<String> serve(int answer) throws IOException {
      try (ServerSocket server = serverSocket) {
        server.setSoTimeout(TIMEOUT_MILLIS);
        try (Socket socket = server.accept();
            BufferedReader reader =
                new BufferedReader(new InputStreamReader(socket.getInputStream()));
            OutputStream output = socket.getOutputStream()) {
          socket.setSoTimeout(TIMEOUT_MILLIS);
          String command = reader.readLine();
          String playerName = reader.readLine();
          if ("Connect".equals(command)) {
            output.write(answer);
            output.flush();
            return Arrays.asList(command, playerName);
          }
          return Arrays.asList(command, playerName, reader.readLine(), reader.readLine());
        }
      }
    }

    @Override
    public void close() throws IOException, InterruptedException {
      serverSocket.close();
      thread.join(TIMEOUT_MILLIS);
    }
  }
}
