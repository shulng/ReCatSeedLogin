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
  private FakePlatform platform;
  private List<String> reloadCalls;
  private FakeOutput output;
  private ProxyAdminCommand command;

  @BeforeEach
  void setUp() {
    sessions = new LoginSessionRegistry();
    platform = new FakePlatform();
    reloadCalls = new ArrayList<>();
    output = new FakeOutput();
    command = new ProxyAdminCommand("cslb", sessions, platform, () -> reloadCalls.add("reload"));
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
            platform,
            () -> {
              throw new IllegalStateException("boom");
            });

    command.execute(new String[] {"reload"}, output);

    assertEquals(Collections.singletonList(MessageKey.INTERNAL_ERROR.get()), output.messages);
    assertEquals(1, platform.errors.size());
  }

  @Test
  void statusReportsAddressAndLoginServerState() {
    platform.loginServerName = "lobby";
    platform.proxyAddress = "127.0.0.1:25565";
    platform.loginServerOnline = true;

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
    platform.online.add("Alice");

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

  private static final class FakePlatform implements ProxyPlatform {
    private String loginServerName = "lobby";
    private List<Pattern> commandWhiteList = Collections.emptyList();
    private String proxyAddress = "127.0.0.1:25565";
    private boolean loginServerOnline = true;
    private final Set<String> online = new HashSet<>();
    private final List<String> errors = new ArrayList<>();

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

    @Override
    public boolean isOnline(String playerName) {
      return online.contains(playerName);
    }

    @Override
    public void sendMessage(String playerName, String message) {}

    @Override
    public void kick(String playerName, String reason) {}

    @Override
    public void dispatch(String playerName, String command) {}

    @Override
    public void error(String message, Throwable error) {
      errors.add(message);
    }

    @Override
    public void warn(String message) {}

    @Override
    public String getProxyAddress() {
      return proxyAddress;
    }

    @Override
    public boolean isLoginServerOnline() {
      return loginServerOnline;
    }
  }

  private static final class FakeOutput implements ProxyCommandOutput {
    private final List<String> messages = new ArrayList<>();

    @Override
    public void send(String message) {
      messages.add(message);
    }
  }
}
