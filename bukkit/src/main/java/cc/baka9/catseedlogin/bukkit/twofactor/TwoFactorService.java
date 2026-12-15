package cc.baka9.catseedlogin.bukkit.twofactor;

import cc.baka9.catseedlogin.bukkit.config.TwoFactorSettings;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.bukkit.scheduling.PluginScheduler;
import cc.baka9.catseedlogin.bukkit.util.RecoveryCodeGenerator;
import cc.baka9.catseedlogin.bukkit.util.TwoFactorMessageUtil;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.model.TotpRecoveryCode;
import cc.baka9.catseedlogin.common.repository.TwoFactorRepository;
import cc.baka9.catseedlogin.common.util.SecretCodec;
import cc.baka9.catseedlogin.common.util.TotpUtil;
import java.util.Collections;
import java.util.List;
import java.util.logging.Logger;
import org.bukkit.entity.Player;

/** 两步验证业务逻辑。指令层只负责解析参数，状态变更全部经过这里。 */
public final class TwoFactorService {
  private final TwoFactorSettings settings;
  private final PlayerCache cache;
  private final LoginSessions sessions;
  private final TwoFactorRepository repository;
  private final TwoFactorState state;
  private final TwoFactorLimiter limiter;
  private final PluginScheduler scheduler;
  private final SecretCodec secretCodec;
  private final Logger logger;
  private final TwoFactorMessageUtil messageUtil;

  public TwoFactorService(
      TwoFactorSettings settings,
      PlayerCache cache,
      LoginSessions sessions,
      TwoFactorRepository repository,
      TwoFactorState state,
      TwoFactorLimiter limiter,
      PluginScheduler scheduler,
      SecretCodec secretCodec,
      Logger logger,
      TwoFactorMessageUtil messageUtil) {
    this.settings = settings;
    this.cache = cache;
    this.sessions = sessions;
    this.repository = repository;
    this.state = state;
    this.limiter = limiter;
    this.scheduler = scheduler;
    this.secretCodec = secretCodec;
    this.logger = logger;
    this.messageUtil = messageUtil;
  }

  public boolean requiresTwoFactor(LoginPlayer player) {
    return settings.isTwoFactorEnabled() && player.isTotpEnabled();
  }

  /** 生成密钥并展示给玩家，确认前不写库。 */
  public boolean enable(Player player) {
    if (!settings.isTwoFactorEnabled()) {
      player.sendMessage(MessageKey.TWO_FACTOR_DISABLED_GLOBAL.get());
      return true;
    }
    String name = player.getName();
    if (!sessions.isLogin(name)) {
      player.sendMessage(MessageKey.TWO_FACTOR_NEED_LOGIN.get());
      return true;
    }
    LoginPlayer loginPlayer = cache.getIgnoreCase(name);
    if (loginPlayer == null) {
      player.sendMessage(MessageKey.TWO_FACTOR_NEED_LOGIN.get());
      return true;
    }
    if (loginPlayer.isTotpEnabled()) {
      player.sendMessage(MessageKey.TWO_FACTOR_ALREADY_ENABLED.get());
      return true;
    }
    String secret = TotpUtil.generateSecret();
    state.putPendingBind(name, secret);
    sendSecret(player, secret);
    return true;
  }

  /** 校验验证码：优先处理待绑定，其次处理待登录验证。 */
  public boolean verify(Player player, String code) {
    String name = player.getName();
    String secret = state.getPendingBind(name);
    if (secret != null) {
      return verifyBind(player, name, secret, code);
    }
    TwoFactorState.PendingLogin pending = state.getPendingLogin(name);
    if (pending != null) {
      return verifyLogin(player, pending, code);
    }
    player.sendMessage(MessageKey.TWO_FACTOR_NO_PENDING.get());
    return true;
  }

  private boolean verifyBind(Player player, String name, String secret, String code) {
    if (!TotpUtil.verify(secret, code, System.currentTimeMillis(), digits(), period(), 1)) {
      handleVerifyFailure(player);
      return true;
    }
    limiter.recordSuccess(player.getUniqueId());
    state.removePendingBind(name);
    enableTwoFactor(player, name, secret);
    return true;
  }

  private boolean verifyLogin(Player player, TwoFactorState.PendingLogin pending, String code) {
    LoginPlayer loginPlayer = pending.getLoginPlayer();
    String secret = secretCodec.decrypt(loginPlayer.getTotpSecret());
    if (secret == null) {
      state.removePendingLogin(loginPlayer.getName());
      player.sendMessage(MessageKey.TWO_FACTOR_SECRET_BROKEN.get());
      return true;
    }
    if (!TotpUtil.verify(secret, code, System.currentTimeMillis(), digits(), period(), 1)) {
      handleVerifyFailure(player);
      return true;
    }
    limiter.recordSuccess(player.getUniqueId());
    state.removePendingLogin(loginPlayer.getName());
    sessions.completeLogin(player, loginPlayer);
    return true;
  }

  /** 使用一次性恢复码完成第二步验证。 */
  public boolean recover(Player player, String code) {
    String name = player.getName();
    TwoFactorState.PendingLogin pending = state.getPendingLogin(name);
    if (pending == null) {
      player.sendMessage(MessageKey.TWO_FACTOR_RECOVER_NOT_PENDING.get());
      return true;
    }
    scheduler.runTaskAsync(() -> {
      TotpRecoveryCode matched = repository.findUnusedRecoveryCode(name, code);
      scheduler.runTask(() -> {
        if (matched == null) {
          handleVerifyFailure(player);
        } else {
          finishRecover(player, pending, matched);
        }
      });
    });
    return true;
  }

  private void finishRecover(
      Player player, TwoFactorState.PendingLogin pending, TotpRecoveryCode matched) {
    String name = pending.getLoginPlayer().getName();
    repository.markRecoveryCodeUsed(name, matched.getCodeHash());
    repository.invalidateRecoveryCodes(name);
    repository.updateSecret(name, null);
    repository.updateEnabled(name, false);
    cache.refresh(name);
    limiter.recordSuccess(player.getUniqueId());
    state.removePendingLogin(name);
    state.setRebindRequired(name);
    sessions.completeLogin(player, pending.getLoginPlayer());
    player.sendMessage(MessageKey.TWO_FACTOR_RECOVER_SUCCESS.get());
  }

  /** 关闭两步验证，只接受 TOTP；成功后作废全部恢复码。 */
  public boolean disable(Player player, String code) {
    String name = player.getName();
    if (!sessions.isLogin(name)) {
      player.sendMessage(MessageKey.TWO_FACTOR_NEED_LOGIN.get());
      return true;
    }
    LoginPlayer loginPlayer = cache.getIgnoreCase(name);
    if (loginPlayer == null || !loginPlayer.isTotpEnabled()) {
      player.sendMessage(MessageKey.TWO_FACTOR_NOT_ENABLED.get());
      return true;
    }
    String secret = secretCodec.decrypt(loginPlayer.getTotpSecret());
    if (secret == null) {
      player.sendMessage(MessageKey.TWO_FACTOR_SECRET_BROKEN.get());
      return true;
    }
    if (!TotpUtil.verify(secret, code, System.currentTimeMillis(), digits(), period(), 1)) {
      handleVerifyFailure(player);
      return true;
    }
    limiter.recordSuccess(player.getUniqueId());
    repository.updateSecret(name, null);
    repository.updateEnabled(name, false);
    repository.invalidateRecoveryCodes(name);
    cache.refresh(name);
    player.sendMessage(MessageKey.TWO_FACTOR_DISABLED.get());
    return true;
  }

  /** 管理员强制关闭，返回目标账号是否真的启用了两步验证。 */
  public boolean disableByAdmin(String name, LoginPlayer loginPlayer) {
    if (loginPlayer == null || !loginPlayer.isTotpEnabled()) {
      return false;
    }
    repository.updateSecret(name, null);
    repository.updateEnabled(name, false);
    repository.invalidateRecoveryCodes(name);
    cache.refresh(name);
    state.removePendingLogin(name);
    return true;
  }

  public void handleVerifyFailure(Player player) {
    boolean exceeded =
        limiter.recordFailure(
            player.getUniqueId(),
            settings.getTwoFactorMaxAttempts(),
            settings.getTwoFactorAttemptWindow() * 1000L);
    if (!exceeded) {
      player.sendMessage(MessageKey.TWO_FACTOR_INVALID_CODE.get());
      return;
    }
    player.sendMessage(MessageKey.TWO_FACTOR_MAX_ATTEMPTS.get());
    player.kickPlayer(MessageKey.TWO_FACTOR_MAX_ATTEMPTS.get());
  }

  private void enableTwoFactor(Player player, String name, String secret) {
    String encrypted;
    try {
      encrypted = secretCodec.encrypt(secret);
    } catch (Exception e) {
      player.sendMessage(MessageKey.TWO_FACTOR_SECRET_BROKEN.get());
      return;
    }
    repository.updateSecret(name, encrypted);
    repository.updateEnabled(name, true);
    cache.refresh(name);
    state.removeRebindRequired(name);
    player.sendMessage(MessageKey.TWO_FACTOR_ENABLED.get());
    scheduler.runTaskAsync(() -> {
      try {
        RecoveryCodeGenerator.Generated generated =
            RecoveryCodeGenerator.generate(name, settings.getTwoFactorRecoveryCodeCount());
        repository.saveRecoveryCodes(name, generated.getEntries());
        scheduler.runTask(() -> showRecoveryCodes(player, generated.getRawCodes()));
      } catch (RuntimeException e) {
        logger.warning("生成恢复码失败: " + name + " - " + e.getMessage());
      }
    });
  }

  private void sendSecret(Player player, String secret) {
    String uri = TotpUtil.buildOtpAuthUri(settings.getTwoFactorIssuer(), player.getName(), secret);
    messageUtil.sendText(player, MessageKey.TWO_FACTOR_SECRET_SENT.get());
    messageUtil.send(
        player,
        Collections.singletonList(
            new TwoFactorMessageUtil.MessageLine(
                MessageKey.TWO_FACTOR_SECRET_LABEL.get(secret),
                secret,
                MessageKey.TWO_FACTOR_SECRET_HOVER.get())));
    messageUtil.send(
        player,
        Collections.singletonList(
            new TwoFactorMessageUtil.MessageLine(
                MessageKey.TWO_FACTOR_URI_LABEL.get(uri),
                uri,
                MessageKey.TWO_FACTOR_URI_HOVER.get())));
    messageUtil.sendText(player, MessageKey.TWO_FACTOR_VERIFY_PROMPT.get());
  }

  private void showRecoveryCodes(Player player, List<String> codes) {
    player.sendMessage(MessageKey.TWO_FACTOR_RECOVERY_WARN.get());
    if (sessions.isFloodgatePlayer(player)) {
      player.sendMessage(MessageKey.TWO_FACTOR_RECOVERY_BEDROCK.get());
    }
    StringBuilder all = new StringBuilder();
    for (String code : codes) {
      if (all.length() > 0) all.append('\n');
      all.append(code);
    }
    messageUtil.send(
        player,
        Collections.singletonList(
            new TwoFactorMessageUtil.MessageLine(
                MessageKey.TWO_FACTOR_RECOVERY_COPY_ALL.get(),
                all.toString(),
                MessageKey.TWO_FACTOR_RECOVERY_COPY_ALL_HOVER.get())));
    for (int i = 0; i < codes.size(); i++) {
      final String code = codes.get(i);
      scheduler.runTaskLater(
          () ->
              messageUtil.send(
                  player,
                  Collections.singletonList(
                      new TwoFactorMessageUtil.MessageLine(
                          code, code, MessageKey.TWO_FACTOR_RECOVERY_ITEM_HOVER.get()))),
          (i + 1) * 3L);
    }
  }

  private int digits() {
    int value = settings.getTwoFactorDigits();
    return value > 0 ? value : TotpUtil.DEFAULT_DIGITS;
  }

  private int period() {
    int value = settings.getTwoFactorPeriod();
    return value > 0 ? value : TotpUtil.DEFAULT_PERIOD;
  }
}
