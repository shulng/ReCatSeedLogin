package cc.baka9.catseedlogin.common.proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProxyLoginGateTest {

  private FakeCommunication communication;
  private FakePlatform platform;
  private LoginSessionRegistry sessions;
  private ProxyLoginGate gate;

  @BeforeEach
  void setUp() {
    communication = new FakeCommunication();
    platform = new FakePlatform();
    sessions = new LoginSessionRegistry();
    gate = new ProxyLoginGate(sessions, communication, new ImmediateScheduler(), platform);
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
    platform.commandWhiteList =
        Collections.singletonList(Pattern.compile("/(?i)l(ogin)?(\\z| .*)"));

    assertFalse(gate.interceptCommand("Bob", "/l secret"));

    assertEquals(0, communication.connectRequests);
    assertFalse(sessions.contains("Bob"));
  }

  @Test
  void nonWhitelistedCommandIsBlockedEvenWhenSimilarToLogin() {
    platform.commandWhiteList =
        Collections.singletonList(Pattern.compile("/(?i)l(ogin)?(\\z| .*)"));

    assertTrue(gate.interceptCommand("Bob", "/loginother secret"));
  }

  @Test
  void serverSwitchRedirectsPlayerUnknownToBackend() {
    communication.connectResult = 0;

    assertTrue(gate.shouldRedirectToLoginServer("Bob"));
    assertFalse(sessions.contains("Bob"));
  }

  @Test
  void serverSwitchAllowsPlayerConfirmedByBackend() {
    communication.connectResult = 1;

    assertFalse(gate.shouldRedirectToLoginServer("Bob"));
    assertTrue(sessions.contains("Bob"));
  }

  @Test
  void serverSwitchFailsClosedOnCommunicationError() {
    communication.connectError = new IllegalStateException("boom");

    assertTrue(gate.shouldRedirectToLoginServer("Bob"));
    assertFalse(sessions.contains("Bob"));
    assertEquals(1, platform.errors.size());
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
  void refreshSessionAddsSessionWhenBackendConfirms() {
    communication.connectResult = 1;

    gate.refreshSessionAsync("Carol");

    assertTrue(sessions.contains("Carol"));
  }

  @Test
  void missingLoginServerKicksPlayerAndWarns() {
    gate.handleMissingLoginServer("Bob");

    assertEquals(1, platform.kicks.size());
    assertTrue(platform.kicks.get(0).startsWith("Bob:"));
    assertEquals(1, platform.warnings.size());
  }

  @Test
  void disconnectRemovesSession() {
    sessions.add("Alice");

    gate.handleDisconnect("Alice");

    assertFalse(sessions.contains("Alice"));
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
    private String loginServerName = "lobby";
    private List<Pattern> commandWhiteList = Collections.emptyList();
    private long keepAliveDelayMillis = 0L;
    private final Set<String> online = new HashSet<>();
    private final List<String> messages = new ArrayList<>();
    private final List<String> kicks = new ArrayList<>();
    private final List<String> commands = new ArrayList<>();
    private final List<String> errors = new ArrayList<>();
    private final List<String> warnings = new ArrayList<>();

    @Override
    public String getLoginServerName() {
      return loginServerName;
    }

    @Override
    public List<Pattern> getCommandWhiteList() {
      return commandWhiteList;
    }

    @Override
    public long getKeepAliveDelayMillis() {
      return keepAliveDelayMillis;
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
    public String getProxyAddress() {
      return "127.0.0.1:25565";
    }

    @Override
    public boolean isLoginServerOnline() {
      return true;
    }
  }
}
