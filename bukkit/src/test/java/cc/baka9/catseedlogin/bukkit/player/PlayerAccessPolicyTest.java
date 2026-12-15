package cc.baka9.catseedlogin.bukkit.player;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.bukkit.platform.FloodgateGateway;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.repository.AccountRepository;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class PlayerAccessPolicyTest {
  private static final String NAME = "Alice";
  private static final UUID UID = UUID.fromString("00000000-0000-0000-0000-000000000001");

  @Test
  void bedrockBypassReturnsTrueWhenEnabledAndFloodgatePlayer() {
    PlayerAccessPolicy policy =
        policy(settings(true, false, false, 0), null, snapshot("10.0.0.1"), floodgate(true, true));
    assertTrue(policy.canBypassLogin(NAME));
  }

  @Test
  void sameIpBypassReturnsTrueForRecentStoredIp() {
    PlayerAccessPolicy policy =
        policy(
            settings(false, true, false, 5),
            cacheWith(NAME, "10.0.0.7"),
            snapshot("10.0.0.7"),
            floodgate(false, false));
    policy.recordExitTime(NAME);
    assertTrue(policy.canBypassLogin(NAME));
  }

  @Test
  void loopbackBypassReturnsTrueWhenAddressIsLoopback() {
    PlayerAccessPolicy policy =
        policy(settings(false, false, true, 0), null, snapshot("127.0.0.1"), floodgate(false, false));
    assertTrue(policy.canBypassLogin(NAME));
  }

  @Test
  void canBypassLoginSkipsPlayerLookupWhenAllBypassesDisabled() {
    PlayerAccessPolicy policy =
        policy(
            settings(false, false, false, 0),
            null,
            name -> {
              throw new AssertionError("玩家查询应跳过");
            },
            floodgate(true, true));
    assertFalse(policy.canBypassLogin(NAME));
  }

  @Test
  void canBypassLoginShortCircuitsInDeclaredOrder() {
    AtomicInteger lookups = new AtomicInteger();
    PlayerLookupGateway lookup =
        name -> {
          lookups.incrementAndGet();
          return snapshot("10.0.0.1");
        };
    PlayerAccessPolicy policy =
        policy(settings(true, true, true, 5), null, lookup, floodgate(true, true));
    assertTrue(policy.canBypassLogin(NAME));
    assertEquals(1, lookups.get());
  }

  @Test
  void fallbackBypassesUseTheSamePlayerSnapshot() {
    AtomicInteger lookups = new AtomicInteger();
    PlayerLookupGateway lookup =
        name -> lookups.incrementAndGet() == 1 ? snapshot("127.0.0.1") : null;
    PlayerAccessPolicy policy =
        policy(settings(true, true, true, 5), null, lookup, floodgate(true, false));
    assertTrue(policy.canBypassLogin(NAME));
    assertEquals(1, lookups.get());
  }

  @Test
  void sameIpBypassUsesSnapshotNameNotLookupArgument() {
    PlayerAccessPolicy policy =
        policy(
            settings(false, true, false, 5),
            cacheWith(NAME, "10.0.0.7"),
            snapshot("10.0.0.7"),
            floodgate(false, false));
    policy.recordExitTime(NAME);
    assertTrue(policy.canBypassLogin("Bob"));
  }

  @Test
  void hasRecentStoredIpRejectsNullAddress() {
    PlayerAccessPolicy policy =
        policy(settings(false, true, false, 5), cacheWith(NAME, "10.0.0.7"),
            snapshot(null), floodgate(false, false));
    policy.recordExitTime(NAME);
    assertFalse(policy.hasRecentStoredIp(snapshot(null)));
  }

  @Test
  void nullSnapshotIsToleratedByLegacyPredicates() {
    PlayerAccessPolicy policy =
        policy(settings(false, true, false, 5), null, snapshot(null), floodgate(false, false));
    assertFalse(policy.isLoopbackPlayer((PlayerSnapshot) null));
    assertFalse(policy.hasRecentStoredIp(null));
    assertFalse(policy.isFloodgatePlayer((PlayerSnapshot) null));
  }

  @Test
  void hasRecentStoredIpRejectsLoopbackAddress() {
    PlayerAccessPolicy policy =
        policy(settings(false, true, false, 5), cacheWith(NAME, "127.0.0.1"),
            snapshot("127.0.0.1"), floodgate(false, false));
    policy.recordExitTime(NAME);
    assertFalse(policy.hasRecentStoredIp(snapshot("127.0.0.1")));
  }

  @Test
  void hasRecentStoredIpWithinTimeoutIsTrue() {
    PlayerAccessPolicy policy =
        policy(settings(false, true, false, 5), cacheWith(NAME, "10.0.0.7"),
            snapshot("10.0.0.7"), floodgate(false, false));
    policy.recordExitTime(NAME);
    assertTrue(policy.hasRecentStoredIp(snapshot("10.0.0.7")));
  }

  @Test
  void hasRecentStoredIpAfterTimeoutIsFalse() throws Exception {
    PlayerAccessPolicy policy =
        policy(settings(false, true, false, 5), cacheWith(NAME, "10.0.0.7"),
            snapshot("10.0.0.7"), floodgate(false, false));
    setExitTime(policy, NAME, System.currentTimeMillis() - 301_000L);
    assertFalse(policy.hasRecentStoredIp(snapshot("10.0.0.7")));
  }

  @Test
  void hasRecentStoredIpTimeoutZeroUsesStoredListWithoutExitTime() {
    PlayerAccessPolicy policy =
        policy(settings(false, true, false, 0), cacheWith(NAME, "10.0.0.7"),
            snapshot("10.0.0.7"), floodgate(false, false));
    assertTrue(policy.hasRecentStoredIp(snapshot("10.0.0.7")));
  }

  @Test
  void floodgateExceptionIsSwallowedAsFalse() {
    PlayerAccessPolicy policy =
        policy(settings(true, false, false, 0), null, snapshot("10.0.0.1"), throwingFloodgate());
    assertFalse(policy.isFloodgatePlayer(snapshot("10.0.0.1")));
    assertFalse(policy.canBypassLogin(NAME));
  }

  @Test
  void snapshotNormalizesBlankAddressToNull() {
    assertNull(new PlayerSnapshot(NAME, UID, "   ").getAddress());
    assertNull(new PlayerSnapshot(NAME, UID, "").getAddress());
    assertEquals("10.0.0.1", new PlayerSnapshot(NAME, UID, " 10.0.0.1 ").getAddress());
  }

  private static PlayerAccessPolicy policy(
      LoginPolicySettings settings,
      PlayerCache cache,
      PlayerSnapshot snapshot,
      FloodgateGateway floodgate) {
    return new PlayerAccessPolicy(settings, cache, name -> snapshot, floodgate);
  }

  private static PlayerAccessPolicy policy(
      LoginPolicySettings settings,
      PlayerCache cache,
      PlayerLookupGateway lookup,
      FloodgateGateway floodgate) {
    return new PlayerAccessPolicy(settings, cache, lookup, floodgate);
  }

  private static PlayerSnapshot snapshot(String address) {
    return new PlayerSnapshot(NAME, UID, address);
  }

  private static LoginPolicySettings settings(
      boolean bedrock, boolean sameIp, boolean loopback, int timeout) {
    return (LoginPolicySettings)
        Proxy.newProxyInstance(
            LoginPolicySettings.class.getClassLoader(),
            new Class<?>[] {LoginPolicySettings.class},
            (proxy, method, args) -> {
              if (method.getName().equals("isBedrockLoginBypass")) return bedrock;
              if (method.getName().equals("isLoginWithSameIp")) return sameIp;
              if (method.getName().equals("isLoopbackLoginBypass")) return loopback;
              if (method.getName().equals("getIpTimeout")) return timeout;
              if (method.getReturnType() == boolean.class) return false;
              if (method.getReturnType() == int.class) return 0;
              if (method.getReturnType() == long.class) return 0L;
              return null;
            });
  }

  private static FloodgateGateway floodgate(boolean available, boolean floodgatePlayer) {
    return new FloodgateGateway() {
      @Override
      public boolean isAvailable() {
        return available;
      }

      @Override
      public String getPlayerPrefix() {
        return "";
      }

      @Override
      public boolean isFloodgatePlayer(UUID uniqueId) {
        return floodgatePlayer;
      }
    };
  }

  private static FloodgateGateway throwingFloodgate() {
    return new FloodgateGateway() {
      @Override
      public boolean isAvailable() {
        return true;
      }

      @Override
      public String getPlayerPrefix() {
        return "";
      }

      @Override
      public boolean isFloodgatePlayer(UUID uniqueId) {
        throw new IllegalStateException("floodgate boom");
      }
    };
  }

  private static PlayerCache cacheWith(String name, String ips) {
    LoginPlayer stored = new LoginPlayer(name, "secret");
    stored.setIps(ips);
    AccountRepository repository =
        (AccountRepository)
            Proxy.newProxyInstance(
                AccountRepository.class.getClassLoader(),
                new Class<?>[] {AccountRepository.class},
                (proxy, method, args) -> {
                  if (method.getName().equals("find")) return stored;
                  if (method.getName().equals("findAll")) {
                    return Collections.singletonList(stored);
                  }
                  if (method.getName().equals("findByIp")) return Collections.emptyList();
                  return null;
                });
    PlayerCache cache = new PlayerCache(repository, null, Logger.getAnonymousLogger());
    cache.refreshSync(name);
    return cache;
  }

  @SuppressWarnings("unchecked")
  private static void setExitTime(PlayerAccessPolicy policy, String name, long time)
      throws Exception {
    Field field = PlayerAccessPolicy.class.getDeclaredField("exitTimes");
    field.setAccessible(true);
    Map<String, Long> exitTimes = (Map<String, Long>) field.get(policy);
    exitTimes.put(name, time);
  }
}
