package cc.baka9.catseedlogin.bukkit.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.bukkit.email.EmailCode;
import cc.baka9.catseedlogin.bukkit.email.EmailCodeStore;
import cc.baka9.catseedlogin.bukkit.testing.TestMessages;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.util.Crypt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class ResetPasswordApplicationServiceTest {
  @Test
  void forgetThenResetChangesPasswordAndNotifies() {
    FakeApplicationPlayer player = new FakeApplicationPlayer("Alice");
    LoginPlayer account = new LoginPlayer("Alice", "oldhash");
    account.setEmail("alice@example.com");
    EmailCodeStore store = new EmailCodeStore();
    List<String[]> sent = new ArrayList<>();
    FakePort port = new FakePort(account, player);
    EmailCodeDelivery delivery =
        new EmailCodeDelivery(
            (to, subject, content) -> sent.add(new String[] {to, subject, content}),
            port::runAsync,
            port::runSync,
            TestMessages::resolve);
    ResetPasswordApplicationService service =
        new ResetPasswordApplicationService(store, delivery, port, TestMessages::resolve);

    assertTrue(service.handle(player, new String[] {"forget"}));
    assertEquals(
        Arrays.asList(
            TestMessages.resolve(MessageKey.RESETPASSWORD_EMAIL_SENDING_MESSAGE),
            TestMessages.resolve(MessageKey.RESETPASSWORD_EMAIL_SENT_MESSAGE)),
        player.messages);
    assertEquals(1, sent.size());
    assertEquals("alice@example.com", sent.get(0)[0]);
    assertEquals(TestMessages.resolve(MessageKey.EMAIL_SUBJECT_RESET_PASSWORD), sent.get(0)[1]);
    EmailCode code = store.get("Alice", EmailCode.Type.ResetPassword).orElse(null);
    assertNotNull(code);

    player.messages.clear();
    assertTrue(service.handle(player, new String[] {"re", code.getCode() + "x", "newpass1"}));
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.RESETPASSWORD_EMAILCODE_INCORRECT)),
        player.messages);

    player.messages.clear();
    assertTrue(service.handle(player, new String[] {"re", code.getCode(), "newpass1"}));
    assertEquals(1, port.updated.size());
    assertTrue(Crypt.match("Alice", "newpass1", port.updated.get(0).getPassword()));
    assertTrue(!store.get("Alice", EmailCode.Type.ResetPassword).isPresent());
    assertEquals(
        Arrays.asList(
            TestMessages.resolve(MessageKey.RESETTING_PASSWORD),
            TestMessages.resolve(MessageKey.RESETPASSWORD_SUCCESS)),
        player.messages);
    assertEquals(1, port.removed);
    assertEquals(1, port.teleportCalls);
    assertEquals(1, port.blankInventoryCalls);
  }

  @Test
  void forgetWithoutEmailShowsNoEmailMessage() {
    FakeApplicationPlayer player = new FakeApplicationPlayer("Alice");
    LoginPlayer account = new LoginPlayer("Alice", "oldhash");
    FakePort port = new FakePort(account, player);
    EmailCodeDelivery delivery =
        new EmailCodeDelivery(
            (to, subject, content) -> {}, port::runAsync, port::runSync, TestMessages::resolve);
    ResetPasswordApplicationService service =
        new ResetPasswordApplicationService(
            new EmailCodeStore(), delivery, port, TestMessages::resolve);

    assertTrue(service.handle(player, new String[] {"forget"}));
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.RESETPASSWORD_EMAIL_NO_SET)),
        player.messages);
  }

  private static final class FakePort implements ResetPasswordApplicationService.Port {
    LoginPlayer account;
    ApplicationPlayer online;
    boolean emailEnabled = true;
    boolean canTp = true;
    boolean protocol = true;
    int removed;
    int teleportCalls;
    int blankInventoryCalls;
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
    public void removeLogin(LoginPlayer loginPlayer) {
      removed++;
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
    public ApplicationPlayer findOnline(String name) {
      return online;
    }

    @Override
    public boolean isCanTpSpawnLocation() {
      return canTp;
    }

    @Override
    public void teleportToSpawn(ApplicationPlayer player) {
      teleportCalls++;
    }

    @Override
    public boolean isProtocolAvailable() {
      return protocol;
    }

    @Override
    public void sendBlankInventory(ApplicationPlayer player) {
      blankInventoryCalls++;
    }
  }
}
