package cc.baka9.catseedlogin.bukkit.twofactor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.bukkit.scheduling.PluginScheduler;
import cc.baka9.catseedlogin.bukkit.scheduling.ScheduledHandle;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.model.TotpRecoveryCode;
import cc.baka9.catseedlogin.common.repository.AccountRepository;
import cc.baka9.catseedlogin.common.repository.TwoFactorRepository;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.logging.Logger;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

class TwoFactorServiceTest {
  private static final String NAME = "Alice";

  @Test
  void disableByAdminReturnsFalseWhenAccountIsNullOrDisabled() {
    FakeTwoFactorRepository repository = new FakeTwoFactorRepository();
    Harness harness = new Harness(repository);

    assertFalse(harness.service.disableByAdmin(NAME, null));
    assertFalse(harness.service.disableByAdmin(NAME, new LoginPlayer(NAME, "x")));
    assertEquals(0, repository.calls.size());
    assertEquals(0, harness.accountRepository.findCalls.size());
  }

  @Test
  void disableByAdminClearsSecretCodesCacheAndPendingLogin() {
    FakeTwoFactorRepository repository = new FakeTwoFactorRepository();
    Harness harness = new Harness(repository);
    LoginPlayer account = new LoginPlayer(NAME, "x");
    account.setTotpEnabled(true);
    harness.state.setPendingLogin(account);

    assertTrue(harness.service.disableByAdmin(NAME, account));

    assertEquals(
        Arrays.asList(
            "updateSecret:Alice:null",
            "updateEnabled:Alice:false",
            "invalidateRecoveryCodes:Alice"),
        repository.calls);
    assertEquals(Arrays.asList(NAME), harness.accountRepository.findCalls);
    assertNull(harness.state.getPendingLogin(NAME));
  }

  private static final class Harness {
    final TwoFactorState state = new TwoFactorState();
    final FakeAccountRepository accountRepository = new FakeAccountRepository();
    final TwoFactorService service;

    Harness(FakeTwoFactorRepository repository) {
      PlayerCache cache =
          new PlayerCache(
              accountRepository, new FakeScheduler(), Logger.getLogger("two-factor-test"));
      service = new TwoFactorService(repository, cache, state);
    }
  }

  private static final class FakeTwoFactorRepository implements TwoFactorRepository {
    final List<String> calls = new ArrayList<>();

    @Override
    public void updateSecret(String name, String secret) {
      calls.add("updateSecret:" + name + ":" + secret);
    }

    @Override
    public void updateEnabled(String name, boolean enabled) {
      calls.add("updateEnabled:" + name + ":" + enabled);
    }

    @Override
    public void saveRecoveryCodes(String name, List<TotpRecoveryCode> codes) {
      calls.add("saveRecoveryCodes:" + name);
    }

    @Override
    public List<TotpRecoveryCode> findRecoveryCodes(String name) {
      return Collections.emptyList();
    }

    @Override
    public TotpRecoveryCode findUnusedRecoveryCode(String name, String rawCode) {
      return null;
    }

    @Override
    public void markRecoveryCodeUsed(String name, String codeHash) {
      calls.add("markRecoveryCodeUsed:" + name);
    }

    @Override
    public void invalidateRecoveryCodes(String name) {
      calls.add("invalidateRecoveryCodes:" + name);
    }
  }

  private static final class FakeAccountRepository implements AccountRepository {
    final List<String> findCalls = new ArrayList<>();

    @Override
    public void add(LoginPlayer player) {}

    @Override
    public void delete(String name) {}

    @Override
    public void update(LoginPlayer player) {}

    @Override
    public LoginPlayer find(String name) {
      findCalls.add(name);
      return null;
    }

    @Override
    public List<LoginPlayer> findAll() {
      return Collections.emptyList();
    }

    @Override
    public List<LoginPlayer> findByIp(String ip) {
      return Collections.emptyList();
    }
  }

  private static final class FakeScheduler implements PluginScheduler {
    @Override
    public ScheduledHandle runTask(Runnable runnable) {
      runnable.run();
      return null;
    }

    @Override
    public ScheduledHandle runTaskAsync(Runnable runnable) {
      runnable.run();
      return null;
    }

    @Override
    public ScheduledHandle runTaskLater(Runnable runnable, long delay) {
      return null;
    }

    @Override
    public ScheduledHandle runTaskTimer(Runnable runnable, long delay, long period) {
      return null;
    }

    @Override
    public ScheduledHandle runTaskLaterAsync(Runnable runnable, long delay) {
      return null;
    }

    @Override
    public ScheduledHandle runTaskTimerAsync(Runnable runnable, long delay, long period) {
      return null;
    }

    @Override
    public void teleport(Player player, Location location) {}

    @Override
    public void updateInventory(Player player) {}
  }
}
