package cc.baka9.catseedlogin.bukkit.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.bukkit.testing.TestMessages;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.util.Crypt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class RegisterApplicationServiceTest {
  @Test
  void successfulRegistrationCreatesSessionAndFiresEvent() {
    FakeApplicationPlayer player = new FakeApplicationPlayer("Alice", "10.0.0.1");
    FakePort port = new FakePort();
    port.cacheLoaded = true;
    RegisterApplicationService service =
        new RegisterApplicationService(port, TestMessages::resolve);

    assertTrue(service.register(player, "abc123", "abc123"));
    assertEquals(1, port.added.size());
    LoginPlayer added = port.added.get(0);
    assertEquals("Alice", added.getName());
    assertTrue(Crypt.match("Alice", "abc123", added.getPassword()));
    assertEquals(Arrays.asList("Alice"), port.refreshed);
    assertEquals(1, port.loginSessions);
    assertEquals(Arrays.asList("Alice"), port.registerEvents);
    assertEquals(1, port.inventoryUpdates);
    assertEquals(1, port.recordCurrentIpCalls);
    assertEquals(
        Arrays.asList(
            TestMessages.resolve(MessageKey.REGISTERING),
            TestMessages.resolve(MessageKey.REGISTER_SUCCESS)),
        player.messages);
    assertEquals(1, port.asyncCalls);
    assertEquals(1, port.syncCalls);
  }

  @Test
  void sameIpLimitShowsTheCountAndAccounts() {
    FakeApplicationPlayer player = new FakeApplicationPlayer("Alice", "10.0.0.1");
    FakePort port = new FakePort();
    port.limit = 2;
    port.byIp = Arrays.asList(new LoginPlayer("X", "x"), new LoginPlayer("Y", "y"));
    RegisterApplicationService service =
        new RegisterApplicationService(port, TestMessages::resolve);

    assertTrue(service.register(player, "abc123", "abc123"));
    assertTrue(port.added.isEmpty());
    String expected =
        TestMessages.resolve(MessageKey.REGISTER_MORE)
            .replace("{count}", "2")
            .replace("{accounts}", "X, Y");
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.REGISTERING), expected), player.messages);
  }

  @Test
  void alreadyLoggedInShortCircuits() {
    FakeApplicationPlayer player = new FakeApplicationPlayer("Alice", "10.0.0.1");
    FakePort port = new FakePort();
    port.login = true;
    RegisterApplicationService service =
        new RegisterApplicationService(port, TestMessages::resolve);

    assertTrue(service.register(player, "abc123", "abc123"));
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.REGISTER_AFTER_LOGIN_ALREADY)),
        player.messages);
    assertTrue(port.added.isEmpty());
  }

  @Test
  void confirmMismatchShortCircuits() {
    FakeApplicationPlayer player = new FakeApplicationPlayer("Alice", "10.0.0.1");
    FakePort port = new FakePort();
    RegisterApplicationService service =
        new RegisterApplicationService(port, TestMessages::resolve);

    assertTrue(service.register(player, "abc123", "abc124"));
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.REGISTER_PASSWORD_CONFIRM_FAIL)),
        player.messages);
    assertEquals(0, port.asyncCalls);
  }

  @Test
  void missingAddressIsAnInternalError() {
    FakeApplicationPlayer player = new FakeApplicationPlayer("Alice", null);
    FakePort port = new FakePort();
    RegisterApplicationService service =
        new RegisterApplicationService(port, TestMessages::resolve);

    assertTrue(service.register(player, "abc123", "abc123"));
    assertEquals(
        Arrays.asList(
            TestMessages.resolve(MessageKey.REGISTERING),
            TestMessages.resolve(MessageKey.INTERNAL_ERROR)),
        player.messages);
    assertFalse(port.asyncCalls > 0);
  }

  private static final class FakePort implements RegisterApplicationService.Port {
    boolean bedrock;
    boolean login;
    boolean register;
    boolean cacheLoaded = true;
    int limit = 99;
    List<LoginPlayer> byIp = new ArrayList<>();
    final List<LoginPlayer> added = new ArrayList<>();
    final List<String> refreshed = new ArrayList<>();
    final List<String> registerEvents = new ArrayList<>();
    int loginSessions;
    int inventoryUpdates;
    int recordCurrentIpCalls;
    int asyncCalls;
    int syncCalls;

    @Override
    public boolean isBedrockLoginBypass(ApplicationPlayer player) {
      return bedrock;
    }

    @Override
    public boolean isLogin(String name) {
      return login;
    }

    @Override
    public boolean isRegister(String name) {
      return register;
    }

    @Override
    public boolean isCacheLoaded() {
      return cacheLoaded;
    }

    @Override
    public int getIpRegisterCountLimit() {
      return limit;
    }

    @Override
    public List<LoginPlayer> findAccountsByIp(String ip) {
      return byIp;
    }

    @Override
    public void addAccount(LoginPlayer loginPlayer) {
      added.add(loginPlayer);
    }

    @Override
    public void refreshCache(String name) {
      refreshed.add(name);
    }

    @Override
    public void addLoginSession(LoginPlayer loginPlayer) {
      loginSessions++;
    }

    @Override
    public void recordCurrentIp(ApplicationPlayer player, LoginPlayer loginPlayer) {
      recordCurrentIpCalls++;
    }

    @Override
    public void fireRegisterEvent(String name) {
      registerEvents.add(name);
    }

    @Override
    public void runAsync(Runnable task) {
      asyncCalls++;
      task.run();
    }

    @Override
    public void runSync(Runnable task) {
      syncCalls++;
      task.run();
    }

    @Override
    public void updateInventory(ApplicationPlayer player) {
      inventoryUpdates++;
    }
  }
}
