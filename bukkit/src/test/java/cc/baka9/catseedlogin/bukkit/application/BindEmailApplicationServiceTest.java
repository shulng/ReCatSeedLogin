package cc.baka9.catseedlogin.bukkit.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.bukkit.email.EmailCode;
import cc.baka9.catseedlogin.bukkit.email.EmailCodeStore;
import cc.baka9.catseedlogin.bukkit.testing.TestMessages;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BindEmailApplicationServiceTest {
  @Test
  void setThenVerifyBindsEmailAndClearsCode() {
    FakeApplicationPlayer player = new FakeApplicationPlayer("Alice");
    LoginPlayer account = new LoginPlayer("Alice", "hash");
    EmailCodeStore store = new EmailCodeStore();
    List<String[]> sent = new ArrayList<>();
    EmailSender sender = (to, subject, content) -> sent.add(new String[] {to, subject, content});
    FakePort port = new FakePort(account, player);
    EmailCodeDelivery delivery =
        new EmailCodeDelivery(sender, port::runAsync, port::runSync, TestMessages::resolve);
    BindEmailApplicationService service =
        new BindEmailApplicationService(store, delivery, port, TestMessages::resolve);

    assertTrue(service.handle(player, new String[] {"set", "alice@example.com"}));
    assertEquals(
        Arrays.asList(
            TestMessages.resolve(MessageKey.SENDING_EMAIL_CODE),
            TestMessages.resolve(MessageKey.EMAIL_SENT_CHECK_INBOX, "alice@example.com"),
            TestMessages.resolve(MessageKey.CHECK_SPAM_FOLDER)),
        player.messages);
    assertEquals(1, sent.size());
    assertEquals("alice@example.com", sent.get(0)[0]);
    assertEquals(TestMessages.resolve(MessageKey.EMAIL_SUBJECT_BIND_EMAIL), sent.get(0)[1]);
    EmailCode code = store.get("Alice", EmailCode.Type.Bind).orElse(null);
    assertNotNull(code);
    assertEquals(
        TestMessages.resolve(
            MessageKey.EMAIL_BIND_EMAIL_CONTENT,
            code.getCode(),
            "Alice",
            code.getDurability() / (1000 * 60)),
        sent.get(0)[2]);

    player.messages.clear();
    assertTrue(service.handle(player, new String[] {"verify", code.getCode() + "x"}));
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.VERIFICATION_CODE_INCORRECT)),
        player.messages);
    assertNull(account.getEmail());

    player.messages.clear();
    assertTrue(service.handle(player, new String[] {"verify", code.getCode()}));
    assertEquals("alice@example.com", account.getEmail());
    assertEquals(1, port.updated.size());
    assertFalse(store.get("Alice", EmailCode.Type.Bind).isPresent());
    assertEquals(
        Arrays.asList(
            TestMessages.resolve(MessageKey.BINDING_EMAIL),
            TestMessages.resolve(MessageKey.EMAIL_BOUND_SUCCESS, "alice@example.com")),
        player.messages);
  }

  @Test
  void emptyArgsAndValidationFailuresReturnExpectedValues() {
    FakeApplicationPlayer player = new FakeApplicationPlayer("Alice");
    LoginPlayer account = new LoginPlayer("Alice", "hash");
    EmailCodeStore store = new EmailCodeStore();
    FakePort port = new FakePort(account, player);
    EmailCodeDelivery delivery =
        new EmailCodeDelivery(
            (to, subject, content) -> {}, port::runAsync, port::runSync, TestMessages::resolve);
    BindEmailApplicationService service =
        new BindEmailApplicationService(store, delivery, port, TestMessages::resolve);

    assertFalse(service.handle(player, new String[0]));
    assertTrue(service.handle(player, new String[] {"set", "not-an-email"}));
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.EMAIL_FORMAT_INVALID)), player.messages);
  }

  @Test
  void emailDisabledShortCircuits() {
    FakeApplicationPlayer player = new FakeApplicationPlayer("Alice");
    LoginPlayer account = new LoginPlayer("Alice", "hash");
    EmailCodeStore store = new EmailCodeStore();
    FakePort port = new FakePort(account, player);
    port.emailEnabled = false;
    EmailCodeDelivery delivery =
        new EmailCodeDelivery(
            (to, subject, content) -> {}, port::runAsync, port::runSync, TestMessages::resolve);
    BindEmailApplicationService service =
        new BindEmailApplicationService(store, delivery, port, TestMessages::resolve);

    assertTrue(service.handle(player, new String[] {"set", "alice@example.com"}));
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.RESETPASSWORD_EMAIL_DISABLE)),
        player.messages);
  }

  private static final class FakePort implements BindEmailApplicationService.Port {
    LoginPlayer account;
    ApplicationPlayer online;
    boolean login = true;
    boolean emailEnabled = true;
    final List<LoginPlayer> updated = new ArrayList<>();
    final List<String> refreshed = new ArrayList<>();

    FakePort(LoginPlayer account, ApplicationPlayer online) {
      this.account = account;
      this.online = online;
    }

    @Override
    public boolean isBedrockLoginBypass(ApplicationPlayer player) {
      return false;
    }

    @Override
    public LoginPlayer findCachedAccount(String name) {
      return account;
    }

    @Override
    public boolean isLogin(String name) {
      return login;
    }

    @Override
    public boolean isEmailEnabled() {
      return emailEnabled;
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
      task.run();
    }

    @Override
    public void runSync(Runnable task) {
      task.run();
    }

    @Override
    public ApplicationPlayer findOnline(UUID uniqueId) {
      return online;
    }
  }
}
