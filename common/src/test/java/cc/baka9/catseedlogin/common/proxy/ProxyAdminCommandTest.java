package cc.baka9.catseedlogin.common.proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.common.i18n.MessageKey;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ProxyAdminCommandTest {

  private LoginSessionRegistry sessions;
  private FakeSettings settings;
  private FakePlayers players;
  private FakeStatusView statusView;
  private List<String> reloadCalls;
  private FakeLogger logger;
  private FakeOutput output;
  private ProxyAdminCommand command;

  @BeforeEach
  void setUp() {
    sessions = new LoginSessionRegistry();
    settings = new FakeSettings();
    players = new FakePlayers();
    statusView = new FakeStatusView();
    reloadCalls = new ArrayList<>();
    logger = new FakeLogger();
    output = new FakeOutput();
    command =
        new ProxyAdminCommand(
            "cslb",
            sessions,
            settings,
            players,
            statusView,
            () -> reloadCalls.add("reload"),
            logger);
  }

  @Test
  void reloadRunsActionAndReportsSuccess() {
    command.execute(new String[] {"reload"}, output);

    assertEquals(Collections.singletonList("reload"), reloadCalls);
    assertEquals(Collections.singletonList(MessageKey.CONFIG_RELOADED.get()), output.messages);
  }

  @Test
  void reloadReportsInternalErrorWhenActionFails() {
    command =
        new ProxyAdminCommand(
            "cslb",
            sessions,
            settings,
            players,
            statusView,
            () -> {
              throw new IllegalStateException("boom");
            },
            logger);

    command.execute(new String[] {"reload"}, output);

    assertEquals(Collections.singletonList(MessageKey.INTERNAL_ERROR.get()), output.messages);
    assertEquals(1, logger.errors.size());
  }

  @Test
  void statusReportsAddressAndLoginServerState() {
    settings.loginServerName = "lobby";
    statusView.proxyAddress = "127.0.0.1:25565";
    statusView.loginServerOnline = true;

    command.execute(new String[] {"status"}, output);

    assertEquals(
        Arrays.asList(
            MessageKey.ADMIN_STATUS_HEADER.get(),
            MessageKey.ADMIN_STATUS_ADDRESS.get("127.0.0.1:25565"),
            MessageKey.ADMIN_STATUS_LOGIN_SERVER.get("lobby"),
            MessageKey.ADMIN_STATUS_LOGIN_SERVER_ONLINE.get()),
        output.messages);
  }

  @Test
  void listReportsLoggedInPlayersAndOfflineOnes() {
    sessions.add("Alice");
    sessions.add("Bob");
    players.online.add("Alice");

    command.execute(new String[] {"list"}, output);

    assertEquals(
        new HashSet<>(
            Arrays.asList(
                MessageKey.ADMIN_LIST_HEADER.get(2),
                MessageKey.ADMIN_LIST_ENTRY.get("Alice"),
                MessageKey.ADMIN_LIST_ENTRY_OFFLINE.get("Bob"))),
        new HashSet<>(output.messages));
  }

  @Test
  void emptyListReportsNoPlayers() {
    command.execute(new String[] {"list"}, output);

    assertEquals(
        Arrays.asList(MessageKey.ADMIN_LIST_HEADER.get(0), MessageKey.ADMIN_LIST_EMPTY.get()),
        output.messages);
  }

  @Test
  void unknownSubCommandPrintsUsage() {
    command.execute(new String[] {"nothing"}, output);

    assertEquals(
        Collections.singletonList(MessageKey.ADMIN_COMMAND_USAGE.get("cslb")), output.messages);
  }

  @Test
  void completeFiltersFirstArgument() {
    assertEquals(Arrays.asList("reload", "status", "list"), command.complete(new String[0]));
    assertEquals(Collections.singletonList("status"), command.complete(new String[] {"sta"}));
    assertTrue(command.complete(new String[] {"reload", "x"}).isEmpty());
  }

  private static final class FakeSettings implements ProxySettings {
    private String loginServerName = "lobby";
    private List<Pattern> commandWhiteList = Collections.emptyList();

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
      return 0L;
    }
  }

  private static final class FakePlayers implements ProxyPlayerDirectory {
    private final Set<String> online = new HashSet<>();

    @Override
    public boolean isOnline(String playerName) {
      return online.contains(playerName);
    }

    @Override
    public void sendMessage(String playerName, String message) {}

    @Override
    public void kick(String playerName, String reason) {}
  }

  private static final class FakeStatusView implements ProxyAdminCommand.StatusView {
    private String proxyAddress = "127.0.0.1:25565";
    private boolean loginServerOnline = true;

    @Override
    public String getProxyAddress() {
      return proxyAddress;
    }

    @Override
    public boolean isLoginServerOnline() {
      return loginServerOnline;
    }
  }

  private static final class FakeLogger implements ProxyLogger {
    private final List<String> errors = new ArrayList<>();

    @Override
    public void error(String message, Throwable error) {
      errors.add(message);
    }

    @Override
    public void warn(String message) {}
  }

  private static final class FakeOutput implements ProxyCommandOutput {
    private final List<String> messages = new ArrayList<>();

    @Override
    public void send(String message) {
      messages.add(message);
    }
  }
}
