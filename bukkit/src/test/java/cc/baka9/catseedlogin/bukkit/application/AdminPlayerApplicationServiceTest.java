package cc.baka9.catseedlogin.bukkit.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.bukkit.testing.TestMessages;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.util.Crypt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

class AdminPlayerApplicationServiceTest {
  @Test
  void deletePlayerRejectsUnknownAccount() {
    FakeApplicationPlayer sender = new FakeApplicationPlayer("Admin");
    FakePort port = new FakePort();
    AdminPlayerApplicationService service =
        new AdminPlayerApplicationService(port, TestMessages::resolve);

    assertTrue(service.delPlayer(sender.messages::add, "Missing"));

    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.ACCOUNT_NOT_EXISTS, "Missing")),
        sender.messages);
    assertEquals(0, port.asyncCalls);
  }

  @Test
  void deletePlayerDeletesAccountAndKicksExactOnlinePlayer() {
    FakeApplicationPlayer sender = new FakeApplicationPlayer("Admin");
    FakeApplicationPlayer online = new FakeApplicationPlayer("Alice");
    FakePort port = new FakePort();
    port.account = new LoginPlayer("Alice", Crypt.encrypt("Alice", "oldpass1"));
    port.exactOnline = online;
    AdminPlayerApplicationService service =
        new AdminPlayerApplicationService(port, TestMessages::resolve);

    assertTrue(service.delPlayer(sender.messages::add, "Alice"));

    assertEquals(Arrays.asList("Alice"), port.deleted);
    assertEquals(Arrays.asList("Alice"), port.refreshed);
    assertEquals(Arrays.asList(port.account), port.removed);
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.ACCOUNT_DELETED, "Alice")), sender.messages);
    assertEquals(Arrays.asList("Alice"), port.exactLookupNames);
    assertEquals(1, port.kickMessages.size());
    assertSame(online, port.kickedPlayers.get(0));
    assertEquals(TestMessages.resolve(MessageKey.ACCOUNT_DELETED_KICK), port.kickMessages.get(0));
  }

  @Test
  void deletePlayerSkipsKickWhenExactPlayerIsOffline() {
    FakeApplicationPlayer sender = new FakeApplicationPlayer("Admin");
    FakeApplicationPlayer online = new FakeApplicationPlayer("Alice");
    online.setOnline(false);
    FakePort port = new FakePort();
    port.account = new LoginPlayer("Alice", Crypt.encrypt("Alice", "oldpass1"));
    port.exactOnline = online;
    AdminPlayerApplicationService service =
        new AdminPlayerApplicationService(port, TestMessages::resolve);

    assertTrue(service.delPlayer(sender.messages::add, "Alice"));

    assertEquals(0, port.kickMessages.size());
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.ACCOUNT_DELETED, "Alice")), sender.messages);
  }

  @Test
  void deletePlayerReportsDatabaseError() {
    FakeApplicationPlayer sender = new FakeApplicationPlayer("Admin");
    FakePort port = new FakePort();
    port.account = new LoginPlayer("Alice", Crypt.encrypt("Alice", "oldpass1"));
    port.failDelete = true;
    AdminPlayerApplicationService service =
        new AdminPlayerApplicationService(port, TestMessages::resolve);

    assertTrue(service.delPlayer(sender.messages::add, "Alice"));

    assertEquals(Arrays.asList(TestMessages.resolve(MessageKey.DATABASE_ERROR)), sender.messages);
    assertEquals(0, port.removed.size());
  }

  @Test
  void twoFactorDisableRejectsUnknownAccount() {
    FakeApplicationPlayer sender = new FakeApplicationPlayer("Admin");
    FakePort port = new FakePort();

    assertTrue(
        new AdminPlayerApplicationService(port, TestMessages::resolve)
            .twoFactorDisable(sender.messages::add, "Missing"));

    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.ACCOUNT_NOT_EXISTS, "Missing")),
        sender.messages);
  }

  @Test
  void twoFactorDisableReportsNotEnabled() {
    FakeApplicationPlayer sender = new FakeApplicationPlayer("Admin");
    FakePort port = new FakePort();
    LoginPlayer account = new LoginPlayer("Alice", "x");
    port.account = account;
    port.disableResult = false;

    assertTrue(
        new AdminPlayerApplicationService(port, TestMessages::resolve)
            .twoFactorDisable(sender.messages::add, "Alice"));

    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.ADMIN_2FA_NOT_ENABLED, "Alice")),
        sender.messages);
    assertEquals(Arrays.asList("Alice"), port.disableCalls);
    assertSame(account, port.disableAccountArgs.get(0));
  }

  @Test
  void twoFactorDisableDisablesAndNotifiesExactOnlinePlayer() {
    FakeApplicationPlayer sender = new FakeApplicationPlayer("Admin");
    FakeApplicationPlayer target = new FakeApplicationPlayer("Alice");
    FakePort port = new FakePort();
    port.account = new LoginPlayer("Alice", "x");
    port.disableResult = true;
    port.exactOnline = target;

    assertTrue(
        new AdminPlayerApplicationService(port, TestMessages::resolve)
            .twoFactorDisable(sender.messages::add, "Alice"));

    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.ADMIN_2FA_DISABLED, "Alice")),
        sender.messages);
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.TWO_FACTOR_DISABLED_BY_ADMIN)),
        target.messages);
    assertEquals(Arrays.asList("Alice"), port.exactLookupNames);
  }

  @Test
  void setPasswordRejectsTooSimplePassword() {
    FakeApplicationPlayer sender = new FakeApplicationPlayer("Admin");
    FakePort port = new FakePort();

    assertTrue(
        new AdminPlayerApplicationService(port, TestMessages::resolve)
            .setPwd(sender.messages::add, "Alice", "abc"));

    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.PASSWORD_TOO_SIMPLE_MSG)), sender.messages);
    assertEquals(0, port.asyncCalls);
  }

  @Test
  void setPasswordRegistersMissingAccount() {
    FakeApplicationPlayer sender = new FakeApplicationPlayer("Admin");
    FakePort port = new FakePort();
    AdminPlayerApplicationService service =
        new AdminPlayerApplicationService(port, TestMessages::resolve);

    assertTrue(service.setPwd(sender.messages::add, "Alice", "newpass1"));

    assertEquals(
        Arrays.asList(
            TestMessages.resolve(MessageKey.SETTING_PASSWORD),
            TestMessages.resolve(MessageKey.ACCOUNT_NOT_EXISTS_REGISTERED)),
        sender.messages);
    assertEquals(1, port.added.size());
    assertTrue(Crypt.match("Alice", "newpass1", port.added.get(0).getPassword()));
    assertEquals(Arrays.asList("Alice"), port.refreshed);
    assertEquals(0, port.removed.size());
  }

  @Test
  void setPasswordUpdatesExistingAccountAndNotifiesOnlinePlayer() {
    FakeApplicationPlayer sender = new FakeApplicationPlayer("Admin");
    FakeApplicationPlayer online = new FakeApplicationPlayer("Alice");
    LoginPlayer account = new LoginPlayer("Alice", Crypt.encrypt("Alice", "oldpass1"));
    FakePort port = new FakePort();
    port.account = account;
    port.online = online;
    port.canTp = true;
    port.protocol = true;
    AdminPlayerApplicationService service =
        new AdminPlayerApplicationService(port, TestMessages::resolve);

    assertTrue(service.setPwd(sender.messages::add, "Alice", "newpass1"));

    assertEquals(
        Arrays.asList(
            TestMessages.resolve(MessageKey.SETTING_PASSWORD),
            TestMessages.resolve(MessageKey.PASSWORD_SET_MSG, "Alice")),
        sender.messages);
    assertEquals(1, port.updated.size());
    assertTrue(Crypt.match("Alice", "newpass1", port.updated.get(0).getPassword()));
    assertTrue(Crypt.match("Alice", "oldpass1", account.getPassword()));
    assertEquals(Arrays.asList("Alice"), port.refreshed);
    assertEquals(Arrays.asList(account), port.removed);
    assertEquals(Arrays.asList("Alice"), port.lookupNames);
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.PASSWORD_RESET_BY_ADMIN)), online.messages);
    assertEquals(1, port.teleportCalls);
    assertEquals(1, port.blankInventoryCalls);
  }

  @Test
  void setPasswordSkipsSpawnTeleportWhenDisabled() {
    FakeApplicationPlayer sender = new FakeApplicationPlayer("Admin");
    FakeApplicationPlayer online = new FakeApplicationPlayer("Alice");
    FakePort port = new FakePort();
    port.account = new LoginPlayer("Alice", Crypt.encrypt("Alice", "oldpass1"));
    port.online = online;
    port.canTp = false;
    port.protocol = true;

    assertTrue(
        new AdminPlayerApplicationService(port, TestMessages::resolve)
            .setPwd(sender.messages::add, "Alice", "newpass1"));

    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.PASSWORD_RESET_BY_ADMIN)), online.messages);
    assertEquals(0, port.teleportCalls);
    assertEquals(0, port.blankInventoryCalls);
  }

  @Test
  void setPasswordReportsDatabaseErrorOnUpdate() {
    FakeApplicationPlayer sender = new FakeApplicationPlayer("Admin");
    FakePort port = new FakePort();
    port.account = new LoginPlayer("Alice", Crypt.encrypt("Alice", "oldpass1"));
    port.failUpdate = true;

    assertTrue(
        new AdminPlayerApplicationService(port, TestMessages::resolve)
            .setPwd(sender.messages::add, "Alice", "newpass1"));

    assertEquals(
        Arrays.asList(
            TestMessages.resolve(MessageKey.SETTING_PASSWORD),
            TestMessages.resolve(MessageKey.DATABASE_ERROR)),
        sender.messages);
    assertEquals(0, port.updated.size());
  }

  private static final class FakePort implements AdminPlayerApplicationService.Port {
    LoginPlayer account;
    boolean disableResult;
    boolean canTp;
    boolean protocol;
    boolean failDelete;
    boolean failUpdate;
    ApplicationPlayer exactOnline;
    ApplicationPlayer online;
    int asyncCalls;
    int syncCalls;
    int teleportCalls;
    int blankInventoryCalls;
    final List<String> deleted = new ArrayList<>();
    final List<LoginPlayer> added = new ArrayList<>();
    final List<LoginPlayer> updated = new ArrayList<>();
    final List<String> refreshed = new ArrayList<>();
    final List<LoginPlayer> removed = new ArrayList<>();
    final List<String> exactLookupNames = new ArrayList<>();
    final List<String> lookupNames = new ArrayList<>();
    final List<String> disableCalls = new ArrayList<>();
    final List<LoginPlayer> disableAccountArgs = new ArrayList<>();
    final List<ApplicationPlayer> kickedPlayers = new ArrayList<>();
    final List<String> kickMessages = new ArrayList<>();

    @Override
    public LoginPlayer findCachedAccount(String name) {
      return account;
    }

    @Override
    public void deleteAccount(String name) {
      if (failDelete) {
        throw new RuntimeException("delete failed");
      }
      deleted.add(name);
    }

    @Override
    public void addAccount(LoginPlayer loginPlayer) {
      added.add(loginPlayer);
    }

    @Override
    public void updateAccount(LoginPlayer loginPlayer) {
      if (failUpdate) {
        throw new RuntimeException("update failed");
      }
      updated.add(loginPlayer);
    }

    @Override
    public void refreshCache(String name) {
      refreshed.add(name);
    }

    @Override
    public void removeLogin(LoginPlayer loginPlayer) {
      removed.add(loginPlayer);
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
    public ApplicationPlayer findOnlineExact(String name) {
      exactLookupNames.add(name);
      return exactOnline;
    }

    @Override
    public ApplicationPlayer findOnline(String name) {
      lookupNames.add(name);
      return online;
    }

    @Override
    public boolean disableTwoFactorByAdmin(String name, LoginPlayer loginPlayer) {
      disableCalls.add(name);
      disableAccountArgs.add(loginPlayer);
      return disableResult;
    }

    @Override
    public void kickPlayer(ApplicationPlayer player, String message) {
      kickedPlayers.add(player);
      kickMessages.add(message);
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
