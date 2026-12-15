package cc.baka9.catseedlogin.common.proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProxyLoginGateTest {

  private FakeCommunication communication;
  private FakePlatform platform;
  private LoginSessionRegistry sessions;
  private ProxyConfiguration configuration;
  private ProxyLoginGate gate;
  private RecordingResolver messageResolver;

  @BeforeEach
  void setUp() {
    communication = new FakeCommunication();
    platform = new FakePlatform();
    sessions = new LoginSessionRegistry();
    configuration = configurationWithCommands();
    messageResolver = new RecordingResolver();
    gate =
        new ProxyLoginGate(
            sessions,
            communication,
            new ImmediateScheduler(),
            platform,
            () -> configuration,
            messageResolver);
  }

  @Test
  void loggedInPlayerPassesCommandGate() {
    sessions.add("Alice");

    assertFalse(gate.interceptCommand("Alice", "/spawn"));

    assertEquals(0, communication.connectRequests);
    assertTrue(platform.commands.isEmpty());
  }

  @Test
  void successfulLoginAddsSessionAndReplaysCommand() {
    communication.connectResult = 1;
    platform.online.add("Bob");

    assertTrue(gate.interceptCommand("Bob", "/spawn"));

    assertTrue(sessions.contains("Bob"));
    assertEquals(1, platform.commands.size());
    assertEquals("Bob:spawn", platform.commands.get(0));
  }

  @Test
  void rejectedLoginKeepsPlayerLoggedOut() {
    communication.connectResult = 0;

    assertTrue(gate.interceptCommand("Bob", "/spawn"));

    assertFalse(sessions.contains("Bob"));
    assertTrue(platform.commands.isEmpty());
  }

  @Test
  void whitelistedCommandIsAllowedBeforeLogin() {
    configuration = configurationWithCommands("/(?i)l(ogin)?(\\z| .*)");

    assertFalse(gate.interceptCommand("Bob", "/l secret"));

    assertEquals(0, communication.connectRequests);
    assertFalse(sessions.contains("Bob"));
  }

  @Test
  void nonWhitelistedCommandIsBlockedEvenWhenSimilarToLogin() {
    configuration = configurationWithCommands("/(?i)l(ogin)?(\\z| .*)");

    assertTrue(gate.interceptCommand("Bob", "/loginother secret"));
  }

  @Test
  void serverSwitchRedirectsPlayerRejectedByBackend() {
    communication.connectResult = 0;
    List<String> redirects = new ArrayList<>();

    gate.handleServerConnect(
        "Bob",
        "survival",
        loginServerName -> {
          redirects.add(loginServerName);
          return true;
        });

    assertEquals(Collections.singletonList("lobby"), redirects);
    assertFalse(sessions.contains("Bob"));
    assertTrue(platform.kicks.isEmpty());
  }

  @Test
  void serverSwitchAllowsPlayerConfirmedByBackend() {
    communication.connectResult = 1;
    List<String> redirects = new ArrayList<>();

    gate.handleServerConnect("Bob", "survival", redirects::add);

    assertTrue(sessions.contains("Bob"));
    assertTrue(redirects.isEmpty());
  }

  @Test
  void serverSwitchAllowsLoggedInPlayerWithoutAskingBackend() {
    sessions.add("Alice");
    List<String> redirects = new ArrayList<>();

    gate.handleServerConnect("Alice", "survival", redirects::add);

    assertEquals(0, communication.connectRequests);
    assertTrue(redirects.isEmpty());
  }

  @Test
  void serverSwitchFailsClosedOnCommunicationError() {
    communication.connectError = new IllegalStateException("boom");
    List<String> redirects = new ArrayList<>();

    gate.handleServerConnect("Bob", "survival", redirects::add);

    assertEquals(Collections.singletonList("lobby"), redirects);
    assertFalse(sessions.contains("Bob"));
    assertEquals(1, platform.errors.size());
  }

  @Test
  void directLoginServerConnectSkipsRefreshWhenPlatformDoesNotNeedIt() {
    communication.connectResult = 1;
    List<String> redirects = new ArrayList<>();

    gate.handleServerConnect("Carol", "lobby", redirects::add);

    assertEquals(0, communication.connectRequests);
    assertFalse(sessions.contains("Carol"));
    assertTrue(redirects.isEmpty());
  }

  @Test
  void directLoginServerConnectRefreshesSessionWhenPlatformNeedsIt() {
    platform.refreshSessionOnLoginServerConnect = true;
    communication.connectResult = 1;
    List<String> redirects = new ArrayList<>();

    gate.handleServerConnect("Carol", "lobby", redirects::add);

    assertEquals(1, communication.connectRequests);
    assertTrue(sessions.contains("Carol"));
    assertTrue(redirects.isEmpty());
  }

  @Test
  void missingLoginServerKicksPlayerAndWarnsInsteadOfRedirecting() {
    communication.connectResult = 0;
    List<String> redirects = new ArrayList<>();

    gate.handleServerConnect(
        "Bob",
        "survival",
        loginServerName -> {
          redirects.add(loginServerName);
          return false;
        });

    assertEquals(Collections.singletonList("lobby"), redirects);
    assertEquals(1, platform.kicks.size());
    assertEquals(
        Collections.singletonList("Bob:" + MessageKey.CHECK_PROXY_CONFIG.getKey()),
        platform.kicks);
    assertEquals(Collections.singletonList(MessageKey.CHECK_PROXY_CONFIG), messageResolver.keys);
    assertEquals(1, platform.warnings.size());
    assertTrue(platform.warnings.get(0).contains("lobby"));
  }

  @Test
  void commandGateReportsRetryMessageWhenAuthenticationFails() {
    communication.connectError = new IllegalStateException("boom");

    assertTrue(gate.interceptCommand("Bob", "/spawn"));

    assertEquals(
        Collections.singletonList("Bob:" + MessageKey.ERROR_PLEASE_RETRY.getKey()),
        platform.messages);
    assertEquals(Collections.singletonList(MessageKey.ERROR_PLEASE_RETRY), messageResolver.keys);
  }

  @Test
  void preLoginDeniesDuplicateLogin() {
    sessions.add("Alice");
    communication.connectResult = 1;

    assertEquals(ProxyLoginGate.PreLoginResult.DENY_ALREADY_LOGGED_IN, gate.checkPreLogin("Alice"));
  }

  @Test
  void preLoginAllowsPlayerUnknownToBackend() {
    sessions.add("Alice");
    communication.connectResult = 0;

    assertEquals(ProxyLoginGate.PreLoginResult.ALLOW, gate.checkPreLogin("Alice"));
  }

  @Test
  void preLoginFailsClosedOnCommunicationError() {
    sessions.add("Alice");
    communication.connectError = new IllegalStateException("boom");

    assertEquals(ProxyLoginGate.PreLoginResult.DENY_ERROR, gate.checkPreLogin("Alice"));
    assertEquals(1, platform.errors.size());
  }

  @Test
  void keepAliveIsSentOnlyForLoginServer() {
    sessions.add("Alice");

    gate.handleLoginServerConnected("Alice", "survival");
    assertTrue(communication.keepAliveRequests.isEmpty());

    gate.handleLoginServerConnected("Alice", "lobby");
    assertEquals(Collections.singletonList("Alice"), communication.keepAliveRequests);
  }

  @Test
  void disconnectRemovesSession() {
    sessions.add("Alice");

    gate.handleDisconnect("Alice");

    assertFalse(sessions.contains("Alice"));
  }

  private static ProxyConfiguration configurationWithCommands(String... commandPatterns) {
    return new ProxyConfiguration("127.0.0.1", 2333, "", "lobby", Arrays.asList(commandPatterns));
  }

  private static final class ImmediateScheduler implements ProxyTaskScheduler {
    @Override
    public void runAsync(Runnable task) {
      task.run();
    }

    @Override
    public void runDelayed(Runnable task, long delay, TimeUnit unit) {
      task.run();
    }
  }

  private static final class RecordingResolver implements MessageResolver {
    private final List<MessageKey> keys = new ArrayList<>();

    @Override
    public String resolve(MessageKey key, Object... arguments) {
      keys.add(key);
      return key.getKey();
    }
  }

  private static final class FakeCommunication implements ProxyCommunication {
    private int connectResult;
    private RuntimeException connectError;
    private int connectRequests;
    private final List<String> keepAliveRequests = new ArrayList<>();

    @Override
    public int sendConnectRequest(String playerName) {
      connectRequests++;
      if (connectError != null) {
        throw connectError;
      }
      return connectResult;
    }

    @Override
    public void sendKeepLoggedInRequest(String playerName) {
      keepAliveRequests.add(playerName);
    }
  }

  private static final class FakePlatform implements ProxyPlatform {
    private boolean refreshSessionOnLoginServerConnect = false;
    private final Set<String> online = new HashSet<>();
    private final List<String> messages = new ArrayList<>();
    private final List<String> kicks = new ArrayList<>();
    private final List<String> commands = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();
    private final List<String> warnings = new ArrayList<>();

    @Override
    public long getKeepAliveDelayMillis() {
      return 0L;
    }

    @Override
    public boolean refreshSessionOnLoginServerConnect() {
      return refreshSessionOnLoginServerConnect;
    }

    @Override
    public boolean isOnline(String playerName) {
      return online.contains(playerName);
    }

    @Override
    public void sendMessage(String playerName, String message) {
      messages.add(playerName + ":" + message);
    }

    @Override
    public void kick(String playerName, String reason) {
      kicks.add(playerName + ":" + reason);
    }

    @Override
    public void dispatch(String playerName, String command) {
      commands.add(playerName + ":" + command);
    }

    @Override
    public void error(String message, Throwable error) {
      errors.add(message);
    }

    @Override
    public void warn(String message) {
      warnings.add(message);
    }

    @Override
    public boolean isServerOnline(String serverName) {
      return true;
    }
  }
}
