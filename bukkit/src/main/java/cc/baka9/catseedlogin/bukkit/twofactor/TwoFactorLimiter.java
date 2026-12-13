package cc.baka9.catseedlogin.bukkit.twofactor;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** 两步验证失败限流。按 UUID 计数，退服不清零。 */
public final class TwoFactorLimiter {
  private final Map<UUID, Attempt> attempts = new ConcurrentHashMap<>();

  private static final class Attempt {
    private int failedCount;
    private long lastAttempt;
  }

  public boolean recordFailure(UUID uuid, int maxAttempts, long windowMillis) {
    if (uuid == null || maxAttempts <= 0) return false;
    Attempt attempt = attempts.computeIfAbsent(uuid, key -> new Attempt());
    long now = System.currentTimeMillis();
    synchronized (attempt) {
      if (attempt.lastAttempt > 0 && now - attempt.lastAttempt > windowMillis) {
        attempt.failedCount = 0;
      }
      attempt.failedCount++;
      attempt.lastAttempt = now;
      return attempt.failedCount >= maxAttempts;
    }
  }

  public void recordSuccess(UUID uuid) {
    if (uuid != null) attempts.remove(uuid);
  }

  public int getFailedCount(UUID uuid) {
    Attempt attempt = attempts.get(uuid);
    if (attempt == null) return 0;
    synchronized (attempt) {
      return attempt.failedCount;
    }
  }

  public void sweep(long windowMillis) {
    long now = System.currentTimeMillis();
    attempts
        .entrySet()
        .removeIf(entry -> {
          Attempt attempt = entry.getValue();
          synchronized (attempt) {
            return attempt.lastAttempt > 0 && now - attempt.lastAttempt > windowMillis;
          }
        });
  }
}
