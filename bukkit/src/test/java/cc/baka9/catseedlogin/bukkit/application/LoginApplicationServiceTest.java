package cc.baka9.catseedlogin.bukkit.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.bukkit.config.EmailSettings;
import cc.baka9.catseedlogin.bukkit.config.TwoFactorSettings;
import cc.baka9.catseedlogin.bukkit.testing.TestMessages;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.util.Crypt;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class LoginApplicationServiceTest {
  private static final Logger LOGGER = Logger.getLogger("LoginApplicationServiceTest");

  @Test
  void successfulArgonLoginCompletesWithoutUpgrade() {
    FakeApplicationPlayer player = new FakeApplicationPlayer("Alice");
    LoginPlayer account = new LoginPlayer("Alice", Crypt.encrypt("Alice", "secret1"));
    FakePort port = new FakePort();
    port.account = account;
    LoginApplicationService service =
        new LoginApplicationService(
            twoFactor(false), email(false), port, LOGGER, TestMessages::resolve);

    assertTrue(service.login(player, "secret1"));
    assertEquals(1, port.completeCalls);
    assertSame(account, port.completed);
    assertEquals(0, port.asyncCalls);
    assertTrue(player.messages.isEmpty());
  }

  @Test
  void wrongPasswordPublishesFailureAndShowsEmailHint() {
    FakeApplicationPlayer player = new FakeApplicationPlayer("Alice");
    LoginPlayer account = new LoginPlayer("Alice", Crypt.encrypt("Alice", "secret1"));
    account.setEmail("alice@example.com");
    FakePort port = new FakePort();
    port.account = account;
    LoginApplicationService service =
        new LoginApplicationService(
            twoFactor(false), email(true), port, LOGGER, TestMessages::resolve);

    assertTrue(service.login(player, "wrong"));
    assertEquals(0, port.completeCalls);
    assertEquals("alice@example.com", port.failedEmail);
    assertEquals(
        Arrays.asList(
            TestMessages.resolve(MessageKey.LOGIN_FAIL),
            TestMessages.resolve(MessageKey.LOGIN_FAIL_IF_FORGET)),
        player.messages);
  }

  @Test
  void twoFactorRequiredDefersCompletion() {
    FakeApplicationPlayer player = new FakeApplicationPlayer("Alice");
    LoginPlayer account = new LoginPlayer("Alice", Crypt.encrypt("Alice", "secret1"));
    account.setTotpEnabled(true);
    FakePort port = new FakePort();
    port.account = account;
    LoginApplicationService service =
        new LoginApplicationService(
            twoFactor(true), email(false), port, LOGGER, TestMessages::resolve);

    assertTrue(service.login(player, "secret1"));
    assertSame(account, port.pendingTwoFactor);
    assertEquals(0, port.completeCalls);
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.TWO_FACTOR_REQUIRED)), player.messages);
  }

  @Test
  void legacyHashIsUpgradedAsynchronously() throws Exception {
    FakeApplicationPlayer player = new FakeApplicationPlayer("Alice");
    Method legacy = Crypt.class.getDeclaredMethod("legacyEncrypt", String.class, String.class);
    legacy.setAccessible(true);
    String legacyHash = (String) legacy.invoke(null, "Alice", "secret1");
    LoginPlayer account = new LoginPlayer("Alice", legacyHash);
    FakePort port = new FakePort();
    port.account = account;
    LoginApplicationService service =
        new LoginApplicationService(
            twoFactor(false), email(false), port, LOGGER, TestMessages::resolve);

    assertTrue(service.login(player, "secret1"));
    assertEquals(1, port.completeCalls);
    assertEquals(1, port.asyncCalls);
    assertEquals(1, port.updated.size());
    assertNotNull(port.updated.get(0));
    assertTrue(Crypt.isArgon2(port.updated.get(0).getPassword()));
    assertEquals(Arrays.asList("Alice"), port.refreshed);
  }

  private static TwoFactorSettings twoFactor(boolean enabled) {
    return setting(TwoFactorSettings.class, "isTwoFactorEnabled", enabled);
  }

  private static EmailSettings email(boolean enabled) {
    return setting(EmailSettings.class, "isEmailEnabled", enabled);
  }

  private static <T> T setting(Class<T> type, String methodName, Object value) {
    return type.cast(
        Proxy.newProxyInstance(
            type.getClassLoader(),
            new Class<?>[] {type},
            (proxy, method, args) -> {
              if (method.getName().equals(methodName)) {
                return value;
              }
              Class<?> returnType = method.getReturnType();
              if (returnType == boolean.class) return false;
              if (returnType == int.class) return 0;
              if (returnType == long.class) return 0L;
              return null;
            }));
  }

  private static final class FakePort implements LoginApplicationService.Port {
    boolean bedrock;
    boolean login;
    LoginPlayer account;
    int completeCalls;
    LoginPlayer completed;
    LoginPlayer pendingTwoFactor;
    String failedEmail;
    int asyncCalls;
    final List<LoginPlayer> updated = new ArrayList<>();
    final List<String> refreshed = new ArrayList<>();

    @Override
    public boolean isBedrockLoginBypass(ApplicationPlayer player) {
      return bedrock;
    }

    @Override
    public boolean isLogin(String name) {
      return login;
    }

    @Override
    public LoginPlayer findCachedAccount(String name) {
      return account;
    }

    @Override
    public void completeLogin(ApplicationPlayer player, LoginPlayer loginPlayer) {
      completeCalls++;
      completed = loginPlayer;
    }

    @Override
    public void setPendingTwoFactor(LoginPlayer loginPlayer) {
      pendingTwoFactor = loginPlayer;
    }

    @Override
    public void publishLoginFailed(ApplicationPlayer player, String email) {
      failedEmail = email;
    }

    @Override
    public void updateAccount(LoginPlayer loginPlayer) {
      updated.add(loginPlayer);
    }

    @Override
    public void refreshCache(String name) {
      refreshed.add(name);
    }

    @Override
    public void runAsync(Runnable task) {
      asyncCalls++;
      task.run();
    }
  }
}
