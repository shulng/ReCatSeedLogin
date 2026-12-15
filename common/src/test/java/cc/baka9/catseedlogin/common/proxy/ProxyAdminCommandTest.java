package cc.baka9.catseedlogin.common.proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.common.i18n.I18n;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProxyAdminCommandTest {

  private LoginSessionRegistry sessions;
  private FakePlatform platform;
  private List<String> reloadCalls;
  private FakeOutput output;
  private ProxyConfiguration configuration;
  private ProxyAdminCommand command;

  @BeforeEach
  void setUp() {
    sessions = new LoginSessionRegistry();
    platform = new FakePlatform();
    reloadCalls = new ArrayList<>();
    output = new FakeOutput();
    configuration =
        new ProxyConfiguration("127.0.0.1", 2333, "", "lobby", Collections.emptyList());
    command =
        new ProxyAdminCommand(
            "cslb",
            sessions,
            platform,
            () -> configuration,
            () -> reloadCalls.add("reload"),
            ProxyAdminCommandTest::render);
  }

  @Test
  void reloadRunsActionAndReportsSuccess() {
    command.execute(new String[] {"reload"}, output);

    assertEquals(Collections.singletonList("reload"), reloadCalls);
    assertEquals(Collections.singletonList(render(MessageKey.CONFIG_RELOADED)), output.messages);
  }

  @Test
  void reloadReportsInternalErrorWhenActionFails() {
    command =
        new ProxyAdminCommand(
            "cslb",
            sessions,
            platform,
            () -> configuration,
            () -> {
              throw new IllegalStateException("boom");
            },
            ProxyAdminCommandTest::render);

    command.execute(new String[] {"reload"}, output);

    assertEquals(Collections.singletonList(render(MessageKey.INTERNAL_ERROR)), output.messages);
    assertEquals(1, platform.errors.size());
  }

  @Test
  void statusReportsAddressAndLoginServerState() {
    configuration =
        new ProxyConfiguration("127.0.0.2", 25565, "", "auth-hub", Collections.emptyList());
    platform.loginServerOnline = true;

    command.execute(new String[] {"status"}, output);

    assertEquals(
        Arrays.asList(
            render(MessageKey.ADMIN_STATUS_HEADER),
            render(MessageKey.ADMIN_STATUS_ADDRESS, "127.0.0.2:25565"),
            render(MessageKey.ADMIN_STATUS_LOGIN_SERVER, "auth-hub"),
            render(MessageKey.ADMIN_STATUS_LOGIN_SERVER_ONLINE)),
        output.messages);
    assertEquals("auth-hub", platform.checkedServerName);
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
                render(MessageKey.ADMIN_LIST_HEADER, 2),
                render(MessageKey.ADMIN_LIST_ENTRY, "Alice"),
                render(MessageKey.ADMIN_LIST_ENTRY_OFFLINE, "Bob"))),
        new HashSet<>(output.messages));
  }

  @Test
  void emptyListReportsNoPlayers() {
    command.execute(new String[] {"list"}, output);

    assertEquals(
        Arrays.asList(
            render(MessageKey.ADMIN_LIST_HEADER, 0), render(MessageKey.ADMIN_LIST_EMPTY)),
        output.messages);
  }

  @Test
  void unknownSubCommandPrintsUsage() {
    command.execute(new String[] {"nothing"}, output);

    assertEquals(
        Collections.singletonList(render(MessageKey.ADMIN_COMMAND_USAGE, "cslb")),
        output.messages);
  }

  @Test
  void completeFiltersFirstArgument() {
    assertEquals(Arrays.asList("reload", "status", "list"), command.complete(new String[0]));
    assertEquals(Collections.singletonList("status"), command.complete(new String[] {"sta"}));
    assertTrue(command.complete(new String[] {"reload", "x"}).isEmpty());
  }

  @Test
  void reloadSwitchesLanguageThroughInjectedResolver(@TempDir Path tempDir) throws IOException {
    Path languages = Files.createDirectories(tempDir.resolve("languages"));
    writeLanguage(languages.resolve("zh-CN.yml"), "已重载", "状态");
    writeLanguage(languages.resolve("en-US.yml"), "Reloaded", "Status");
    I18n i18n = new I18n(tempDir.toFile(), name -> null);
    i18n.setLocale("en-US");

    command =
        new ProxyAdminCommand(
            "cslb",
            sessions,
            platform,
            () -> configuration,
            () -> i18n.setLocale("zh-CN"),
            i18n);

    command.execute(new String[] {"reload"}, output);

    assertEquals(Collections.singletonList("已重载"), output.messages);

    output.messages.clear();
    command.execute(new String[] {"status"}, output);
    assertEquals("状态", output.messages.get(0));
  }

  private static String render(MessageKey key, Object... arguments) {
    return arguments.length == 0 ? key.getKey() : key.getKey() + Arrays.toString(arguments);
  }

  private static void writeLanguage(Path file, String reloaded, String status) throws IOException {
    Files.write(
        file,
        Arrays.asList("CONFIG_RELOADED: " + reloaded, "ADMIN_STATUS_HEADER: " + status),
        StandardCharsets.UTF_8);
  }

  private static final class FakePlatform implements ProxyPlatform {
    private String checkedServerName;
    private boolean loginServerOnline = true;
    private final Set<String> online = new HashSet<>();
    private final List<String> errors = new ArrayList<>();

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
    public boolean isServerOnline(String serverName) {
      checkedServerName = serverName;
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
