package cc.baka9.catseedlogin.bukkit.application;

import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.bukkit.platform.BukkitLoginCompletion;
import cc.baka9.catseedlogin.bukkit.platform.BukkitPlatformAdapter;
import cc.baka9.catseedlogin.bukkit.scheduling.PluginScheduler;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorLimiter;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorState;
import cc.baka9.catseedlogin.bukkit.util.TwoFactorMessageUtil;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.model.MessageLine;
import cc.baka9.catseedlogin.common.model.TotpRecoveryCode;
import cc.baka9.catseedlogin.common.repository.TwoFactorRepository;
import cc.baka9.catseedlogin.common.util.SecretCodec;
import java.util.List;
import java.util.UUID;

/** 两步验证 Port 的 Bukkit 适配器：只做平台协作器转发，不承载用例逻辑。 */
final class TwoFactorApplicationPortAdapter implements TwoFactorApplicationService.Port {
  private final PlayerCache cache;
  private final LoginSessions sessions;
  private final BukkitLoginCompletion loginCompletion;
  private final TwoFactorState twoFactorState;
  private final TwoFactorLimiter twoFactorLimiter;
  private final SecretCodec secretCodec;
  private final TwoFactorRepository twoFactorRepository;
  private final TwoFactorMessageUtil twoFactorMessageUtil;
  private final PluginScheduler scheduler;

  TwoFactorApplicationPortAdapter(
      PlayerCache cache,
      LoginSessions sessions,
      BukkitLoginCompletion loginCompletion,
      TwoFactorState twoFactorState,
      TwoFactorLimiter twoFactorLimiter,
      SecretCodec secretCodec,
      TwoFactorRepository twoFactorRepository,
      TwoFactorMessageUtil twoFactorMessageUtil,
      PluginScheduler scheduler) {
    this.cache = cache;
    this.sessions = sessions;
    this.loginCompletion = loginCompletion;
    this.twoFactorState = twoFactorState;
    this.twoFactorLimiter = twoFactorLimiter;
    this.secretCodec = secretCodec;
    this.twoFactorRepository = twoFactorRepository;
    this.twoFactorMessageUtil = twoFactorMessageUtil;
    this.scheduler = scheduler;
  }

  @Override
  public boolean isLogin(String name) {
    return sessions.isLogin(name);
  }

  @Override
  public LoginPlayer findCachedAccount(String name) {
    return cache.getIgnoreCase(name);
  }

  @Override
  public void completeLogin(ApplicationPlayer player, LoginPlayer loginPlayer) {
    loginCompletion.completeLogin(BukkitApplicationGateway.unwrap(player), loginPlayer);
  }

  @Override
  public void refreshCache(String name) {
    cache.refresh(name);
  }

  @Override
  public void runAsync(Runnable task) {
    scheduler.runTaskAsync(task);
  }

  @Override
  public void runSync(Runnable task) {
    scheduler.runTask(task);
  }

  @Override
  public void kickPlayer(ApplicationPlayer player, String message) {
    BukkitApplicationGateway.unwrap(player).kickPlayer(message);
  }

  @Override
  public boolean isFloodgatePlayer(ApplicationPlayer player) {
    return sessions.isFloodgatePlayer(
        BukkitPlatformAdapter.snapshotOf(BukkitApplicationGateway.unwrap(player)));
  }

  @Override
  public String getPendingBind(String name) {
    return twoFactorState.getPendingBind(name);
  }

  @Override
  public void putPendingBind(String name, String secret) {
    twoFactorState.putPendingBind(name, secret);
  }

  @Override
  public void removePendingBind(String name) {
    twoFactorState.removePendingBind(name);
  }

  @Override
  public LoginPlayer getPendingLogin(String name) {
    TwoFactorState.PendingLogin pending = twoFactorState.getPendingLogin(name);
    return pending == null ? null : pending.getLoginPlayer();
  }

  @Override
  public void removePendingLogin(String name) {
    twoFactorState.removePendingLogin(name);
  }

  @Override
  public void setRebindRequired(String name) {
    twoFactorState.setRebindRequired(name);
  }

  @Override
  public void removeRebindRequired(String name) {
    twoFactorState.removeRebindRequired(name);
  }

  @Override
  public void recordSuccess(UUID uniqueId) {
    twoFactorLimiter.recordSuccess(uniqueId);
  }

  @Override
  public boolean recordFailure(UUID uniqueId, int maxAttempts, long windowMillis) {
    return twoFactorLimiter.recordFailure(uniqueId, maxAttempts, windowMillis);
  }

  @Override
  public String encryptSecret(String secret) throws Exception {
    return secretCodec.encrypt(secret);
  }

  @Override
  public String decryptSecret(String encrypted) {
    return secretCodec.decrypt(encrypted);
  }

  @Override
  public void updateSecret(String name, String secret) {
    twoFactorRepository.updateSecret(name, secret);
  }

  @Override
  public void updateEnabled(String name, boolean enabled) {
    twoFactorRepository.updateEnabled(name, enabled);
  }

  @Override
  public void saveRecoveryCodes(String name, List<TotpRecoveryCode> codes) {
    twoFactorRepository.saveRecoveryCodes(name, codes);
  }

  @Override
  public TotpRecoveryCode findUnusedRecoveryCode(String name, String code) {
    return twoFactorRepository.findUnusedRecoveryCode(name, code);
  }

  @Override
  public void markRecoveryCodeUsed(String name, String codeHash) {
    twoFactorRepository.markRecoveryCodeUsed(name, codeHash);
  }

  @Override
  public void invalidateRecoveryCodes(String name) {
    twoFactorRepository.invalidateRecoveryCodes(name);
  }

  @Override
  public void runTaskLater(Runnable task, long delay) {
    scheduler.runTaskLater(task, delay);
  }

  @Override
  public void send(ApplicationPlayer player, List<MessageLine> lines) {
    if (player == null || lines == null || lines.isEmpty()) {
      return;
    }
    twoFactorMessageUtil.send(BukkitApplicationGateway.unwrap(player), lines);
  }

  @Override
  public void sendText(ApplicationPlayer player, String text) {
    if (player == null) {
      return;
    }
    twoFactorMessageUtil.sendText(BukkitApplicationGateway.unwrap(player), text);
  }
}
