package cc.baka9.catseedlogin.bukkit.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.repository.AccountRepository;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Queue;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class PlayerIpHistoryTest {
  private final LoginPlayer account = new LoginPlayer("Alice", "password");
  private final Queue<Runnable> deferred = new ArrayDeque<>();
  private final List<String> writes = new ArrayList<>();
  private final RecordingRepository accounts = new RecordingRepository();
  private final PlayerIpHistory history =
      new PlayerIpHistory(
          accounts,
          name -> writes.add("refresh " + name),
          deferred::add,
          Logger.getAnonymousLogger());

  @Test
  void retainsTenDistinctAddressesAndSavesBeforeRefreshing() {
    account.setIps(
        "10.0.0.1;10.0.0.2;10.0.0.3;10.0.0.4;10.0.0.5;10.0.0.6;10.0.0.7;"
            + "10.0.0.8;10.0.0.9;10.0.0.10;10.0.0.11;10.0.0.12;10.0.0.1");

    history.record(player("10.0.0.4"), account);

    assertEquals(
        "10.0.0.3;10.0.0.5;10.0.0.6;10.0.0.7;10.0.0.8;10.0.0.9;"
            + "10.0.0.10;10.0.0.11;10.0.0.12;10.0.0.4",
        account.getIps());
    assertTrue(writes.isEmpty());
    assertEquals(1, deferred.size());

    deferred.remove().run();

    assertSame(account, accounts.saved);
    assertEquals(Arrays.asList("save Alice", "refresh Alice"), writes);
  }

  @Test
  void skipsMissingConnectionAddresses() {
    account.setIps("10.0.0.8");

    history.record(null, account);
    history.record(player(null), account);

    assertEquals("10.0.0.8", account.getIps());
    assertTrue(deferred.isEmpty());
  }

  @Test
  void failedWriteDoesNotTriggerCacheRefresh() {
    accounts.fail = true;
    history.record(player("10.0.0.4"), account);

    deferred.remove().run();

    assertEquals("10.0.0.4", account.getIps());
    assertEquals(Arrays.asList("save Alice"), writes);
  }

  private static PlayerSnapshot player(String address) {
    return new PlayerSnapshot(
        "Alice", UUID.fromString("00000000-0000-0000-0000-000000000001"), address);
  }

  private final class RecordingRepository implements AccountRepository {
    private LoginPlayer saved;
    private boolean fail;

    @Override
    public void update(LoginPlayer player) {
      writes.add("save " + player.getName());
      if (fail) {
        throw new IllegalStateException("数据库写入失败");
      }
      saved = player;
    }

    @Override
    public void add(LoginPlayer player) {
      throw new UnsupportedOperationException();
    }

    @Override
    public void delete(String name) {
      throw new UnsupportedOperationException();
    }

    @Override
    public LoginPlayer find(String name) {
      throw new UnsupportedOperationException();
    }

    @Override
    public List<LoginPlayer> findAll() {
      throw new UnsupportedOperationException();
    }

    @Override
    public List<LoginPlayer> findByIp(String ip) {
      throw new UnsupportedOperationException();
    }
  }
}
