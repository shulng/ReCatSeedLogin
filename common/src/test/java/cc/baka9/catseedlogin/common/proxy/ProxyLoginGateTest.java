package cc.baka9.catseedlogin.common.proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.common.communication.BaseCommunication;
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
  private FakeSettings settings;
  private FakePlayers players;
  private FakeDispatcher dispatcher;
  private FakeLogger logger;
  private LoginSessionRegistry sessions;
  private ProxyLoginGate gate;

  @BeforeEach
  void setUp() {
    communication = new FakeCommunication();
    settings = new FakeSettings();
    players = new FakePlayers();
    dispatcher = new FakeDispatcher();
    logger = new FakeLogger();
    sessions = new LoginSessionRegistry();
    gate =
        new ProxyLoginGate(
            sessions,
            communication,
            new ImmediateScheduler(),
            settings,
            players,
            dispatcher,
            logger);
  }

  @Test
  void loggedInPlayerPassesCommandGate() {
    sessions.add("Alice");

    assertFalse(gate.interceptCommand("Alice", "/spawn"));

    assertEquals(0, communication.connectRequests);
    assertTrue(dispatcher.commands.isEmpty());
  }

  @Test
  void successfulLoginAddsSessionAndReplaysCommand() {
    communication.connectResult = 1;
    players.online.add("Bob");

    assertTrue(gate.interceptCommand("Bob", "/spawn"));

    assertTrue(sessions.contains("Bob"));
    assertEquals(1, dispatcher.commands.size());
    assertEquals("Bob:spawn", dispatcher.commands.get(0));
  }

  @Test
  void rejectedLoginKeepsPlayerLoggedOut() {
    communication.connectResult = 0;

    assertTrue(gate.interceptCommand("Bob", "/spawn"));

    assertFalse(sessions.contains("Bob"));
    assertTrue(dispatcher.commands.isEmpty());
  }

  @Test
  void whitelistedCommandIsAllowedBeforeLogin() {
    settings.commandWhiteList =
        Collections.singletonList(Pattern.compile("/(?i)l(ogin)?(\\z| .*)"));

    assertFalse(gate.interceptCommand("Bob", "/l secret"));

    assertEquals(0, communication.connectRequests);
    assertFalse(sessions.contains("Bob"));
  }

  @Test
  void nonWhitelistedCommandIsBlockedEvenWhenSimilarToLogin() {
    settings.commandWhiteList =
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
    assertEquals(1, logger.errors.size());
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

    assertEquals(1, players.kicks.size());
    assertTrue(players.kicks.get(0).startsWith("Bob:"));
    assertEquals(1, logger.warnings.size());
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

  private static final class FakeCommunication extends BaseCommunication {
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

    @Override
    protected String getProxyHost() {
      return "127.0.0.1";
    }

    @Override
    protected int getProxyPort() {
      return 0;
    }

    @Override
    protected void logError(String message, Exception e) {}

    @Override
    protected void logWarning(String message) {}

    @Override
    protected String getAuthKey() {
      return "";
    }
  }

  private static final class FakeSettings implements ProxySettings {
    private String loginServerName = "lobby";
    private List<Pattern> commandWhiteList = Collections.emptyList();
    private long keepAliveDelayMillis = 0L;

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
  }

  private static final class FakePlayers implements ProxyPlayerDirectory {
    private final Set<String> online = new HashSet<>();
    private final List<String> messages = new ArrayList<>();
    private final List<String> kicks = new ArrayList<>();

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
  }

  private static final class FakeDispatcher implements ProxyCommandDispatcher {
    private final List<String> commands = new ArrayList<>();

    @Override
    public void dispatch(String playerName, String command) {
      commands.add(playerName + ":" + command);
    }
  }

  private static final class FakeLogger implements ProxyLogger {
    private final List<String> errors = new ArrayList<>();
    private final List<String> warnings = new ArrayList<>();

    @Override
    public void error(String message, Throwable error) {
      errors.add(message);
    }

    @Override
    public void warn(String message) {
      warnings.add(message);
    }
  }
}
