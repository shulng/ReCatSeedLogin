package cc.baka9.catseedlogin.bukkit.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.bukkit.testing.TestMessages;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.util.Crypt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ChangePasswordApplicationServiceTest {
  @Test
  void successfulChangeUpdatesAccountAndNotifiesOnlinePlayer() {
    FakeApplicationPlayer player = new FakeApplicationPlayer("Alice");
    LoginPlayer account = new LoginPlayer("Alice", Crypt.encrypt("Alice", "oldpass1"));
    FakePort port = new FakePort();
    port.account = account;
    port.login = true;
    port.canTp = true;
    port.protocol = true;
    port.onlinePlayer = player;
    ChangePasswordApplicationService service =
        new ChangePasswordApplicationService(port, TestMessages::resolve);

    assertTrue(service.changePassword(player, "oldpass1", "newpass1", "newpass1"));
    assertEquals(1, port.updated.size());
    assertTrue(Crypt.match("Alice", "newpass1", port.updated.get(0).getPassword()));
    assertTrue(Crypt.match("Alice", "oldpass1", account.getPassword()));
    assertEquals(Arrays.asList("Alice"), port.refreshed);
    assertEquals(1, port.removed);
    assertEquals(1, port.saveLocationCalls);
    assertEquals(1, port.teleportCalls);
    assertEquals(1, port.blankInventoryCalls);
    assertEquals(
        Arrays.asList(
            TestMessages.resolve(MessageKey.CHANGING_PASSWORD),
            TestMessages.resolve(MessageKey.CHANGEPASSWORD_SUCCESS)),
        player.messages);
  }

  @Test
  void wrongOldPasswordIsRejected() {
    FakeApplicationPlayer player = new FakeApplicationPlayer("Alice");
    FakePort port = new FakePort();
    port.account = new LoginPlayer("Alice", Crypt.encrypt("Alice", "oldpass1"));
    port.login = true;
    ChangePasswordApplicationService service =
        new ChangePasswordApplicationService(port, TestMessages::resolve);

    assertTrue(service.changePassword(player, "wrong", "newpass1", "newpass1"));
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.CHANGEPASSWORD_OLDPASSWORD_INCORRECT)),
        player.messages);
    assertEquals(0, port.updated.size());
  }

  @Test
  void notLoggedInAndNotRegisteredMessages() {
    FakeApplicationPlayer player = new FakeApplicationPlayer("Alice");
    FakePort port = new FakePort();

    assertEquals(
        true,
        new ChangePasswordApplicationService(port, TestMessages::resolve)
            .changePassword(player, "oldpass1", "newpass1", "newpass1"));
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.CHANGEPASSWORD_NOREGISTER)), player.messages);

    port.account = new LoginPlayer("Alice", "x");
    assertTrue(
        new ChangePasswordApplicationService(port, TestMessages::resolve)
            .changePassword(player, "oldpass1", "newpass1", "newpass1"));
    assertEquals(TestMessages.resolve(MessageKey.CHANGEPASSWORD_NOLOGIN), player.messages.get(1));
  }

  private static final class FakePort implements ChangePasswordApplicationService.Port {
    LoginPlayer account;
    boolean login;
    boolean cacheLoaded = true;
    boolean canTp;
    boolean protocol;
    int removed;
    int saveLocationCalls;
    int teleportCalls;
    int blankInventoryCalls;
    ApplicationPlayer onlinePlayer;
    final List<LoginPlayer> updated = new ArrayList<>();
    final List<String> refreshed = new ArrayList<>();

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
    public boolean isCacheLoaded() {
      return cacheLoaded;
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
    public ApplicationPlayer findOnline(UUID uniqueId) {
      return onlinePlayer;
    }

    @Override
    public void saveLocation(ApplicationPlayer player) {
      saveLocationCalls++;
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
