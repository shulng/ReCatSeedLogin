package cc.baka9.catseedlogin.bukkit.application;

import cc.baka9.catseedlogin.bukkit.config.TwoFactorSettings;
import cc.baka9.catseedlogin.bukkit.util.RecoveryCodeGenerator;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.model.TotpRecoveryCode;
import cc.baka9.catseedlogin.common.util.TotpUtil;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

/** 两步验证用例：绑定、验证、恢复与关闭。 */
public final class TwoFactorApplicationService {
  private final TwoFactorSettings settings;
  private final Port port;
  private final Logger logger;

  public TwoFactorApplicationService(TwoFactorSettings settings, Port port, Logger logger) {
    this.settings = settings;
    this.port = port;
    this.logger = logger;
  }

  /** 两步验证用例依赖的平台能力端口。 */
  public interface Port {
    boolean isLogin(String name);

    LoginPlayer findCachedAccount(String name);

    void completeLogin(ApplicationPlayer player, LoginPlayer loginPlayer);

    boolean isFloodgatePlayer(ApplicationPlayer player);

    String getPendingBind(String name);

    void putPendingBind(String name, String secret);

    void removePendingBind(String name);

    LoginPlayer getPendingLogin(String name);

    void removePendingLogin(String name);

    void setRebindRequired(String name);

    void removeRebindRequired(String name);

    void recordSuccess(UUID uniqueId);

    boolean recordFailure(UUID uniqueId, int maxAttempts, long windowMillis);

    String encryptSecret(String secret) throws Exception;

    String decryptSecret(String encrypted);

    void updateSecret(String name, String secret);

    void updateEnabled(String name, boolean enabled);

    void saveRecoveryCodes(String name, List<TotpRecoveryCode> codes);

    TotpRecoveryCode findUnusedRecoveryCode(String name, String code);

    void markRecoveryCodeUsed(String name, String codeHash);

    void invalidateRecoveryCodes(String name);

    void refreshCache(String name);

    void runAsync(Runnable task);

    void runSync(Runnable task);

    void runTaskLater(Runnable task, long delay);

    void kickPlayer(ApplicationPlayer player, String message);

    void send(ApplicationPlayer player, List<MessageLine> lines);

    void sendText(ApplicationPlayer player, String text);
  }

  /** 一条可点击 / 带悬浮提示的消息，由平台端口负责转成 adventure 或纯文本。 */
  public static final class MessageLine {
    private final String text;
    private final String copyText;
    private final String hoverText;

    public MessageLine(String text) {
      this(text, null, null);
    }

    public MessageLine(String text, String copyText, String hoverText) {
      this.text = text == null ? "" : text;
      this.copyText = copyText;
      this.hoverText = hoverText;
    }

    public String getText() {
      return text;
    }

    public String getCopyText() {
      return copyText;
    }

    public String getHoverText() {
      return hoverText;
    }
  }

  public boolean requiresTwoFactor(LoginPlayer player) {
    return settings.isTwoFactorEnabled() && player.isTotpEnabled();
  }

  /** 生成密钥并展示给玩家，确认前不写库。 */
  public boolean enable(ApplicationPlayer player) {
    if (!settings.isTwoFactorEnabled()) {
      player.sendMessage(MessageKey.TWO_FACTOR_DISABLED_GLOBAL.get());
      return true;
    }
    String name = player.getName();
    if (!port.isLogin(name)) {
      player.sendMessage(MessageKey.TWO_FACTOR_NEED_LOGIN.get());
      return true;
    }
    LoginPlayer loginPlayer = port.findCachedAccount(name);
    if (loginPlayer == null) {
      player.sendMessage(MessageKey.TWO_FACTOR_NEED_LOGIN.get());
      return true;
    }
    if (loginPlayer.isTotpEnabled()) {
      player.sendMessage(MessageKey.TWO_FACTOR_ALREADY_ENABLED.get());
      return true;
    }
    String secret = TotpUtil.generateSecret();
    port.putPendingBind(name, secret);
    sendSecret(player, secret);
    return true;
  }

  /** 校验验证码：优先处理待绑定，其次处理待登录验证。 */
  public boolean verify(ApplicationPlayer player, String code) {
    String name = player.getName();
    String secret = port.getPendingBind(name);
    if (secret != null) {
      return verifyBind(player, name, secret, code);
    }
    LoginPlayer pending = port.getPendingLogin(name);
    if (pending != null) {
      return verifyLogin(player, pending, code);
    }
    player.sendMessage(MessageKey.TWO_FACTOR_NO_PENDING.get());
    return true;
  }

  private boolean verifyBind(ApplicationPlayer player, String name, String secret, String code) {
    if (!TotpUtil.verify(secret, code, System.currentTimeMillis(), digits(), period(), 1)) {
      handleVerifyFailure(player);
      return true;
    }
    port.recordSuccess(player.getUniqueId());
    port.removePendingBind(name);
    enableTwoFactor(player, name, secret);
    return true;
  }

  private boolean verifyLogin(ApplicationPlayer player, LoginPlayer loginPlayer, String code) {
    String secret = port.decryptSecret(loginPlayer.getTotpSecret());
    if (secret == null) {
      port.removePendingLogin(loginPlayer.getName());
      player.sendMessage(MessageKey.TWO_FACTOR_SECRET_BROKEN.get());
      return true;
    }
    if (!TotpUtil.verify(secret, code, System.currentTimeMillis(), digits(), period(), 1)) {
      handleVerifyFailure(player);
      return true;
    }
    port.recordSuccess(player.getUniqueId());
    port.removePendingLogin(loginPlayer.getName());
    port.completeLogin(player, loginPlayer);
    return true;
  }

  /** 使用一次性恢复码完成第二步验证。 */
  public boolean recover(ApplicationPlayer player, String code) {
    String name = player.getName();
    LoginPlayer pending = port.getPendingLogin(name);
    if (pending == null) {
      player.sendMessage(MessageKey.TWO_FACTOR_RECOVER_NOT_PENDING.get());
      return true;
    }
    port.runAsync(
        () -> {
          TotpRecoveryCode matched = port.findUnusedRecoveryCode(name, code);
          port.runSync(
              () -> {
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
      ApplicationPlayer player, LoginPlayer pending, TotpRecoveryCode matched) {
    String name = pending.getName();
    port.markRecoveryCodeUsed(name, matched.getCodeHash());
    port.invalidateRecoveryCodes(name);
    port.updateSecret(name, null);
    port.updateEnabled(name, false);
    port.refreshCache(name);
    port.recordSuccess(player.getUniqueId());
    port.removePendingLogin(name);
    port.setRebindRequired(name);
    port.completeLogin(player, pending);
    player.sendMessage(MessageKey.TWO_FACTOR_RECOVER_SUCCESS.get());
  }

  /** 关闭两步验证，只接受 TOTP；成功后作废全部恢复码。 */
  public boolean disable(ApplicationPlayer player, String code) {
    String name = player.getName();
    if (!port.isLogin(name)) {
      player.sendMessage(MessageKey.TWO_FACTOR_NEED_LOGIN.get());
      return true;
    }
    LoginPlayer loginPlayer = port.findCachedAccount(name);
    if (loginPlayer == null || !loginPlayer.isTotpEnabled()) {
      player.sendMessage(MessageKey.TWO_FACTOR_NOT_ENABLED.get());
      return true;
    }
    String secret = port.decryptSecret(loginPlayer.getTotpSecret());
    if (secret == null) {
      player.sendMessage(MessageKey.TWO_FACTOR_SECRET_BROKEN.get());
      return true;
    }
    if (!TotpUtil.verify(secret, code, System.currentTimeMillis(), digits(), period(), 1)) {
      handleVerifyFailure(player);
      return true;
    }
    port.recordSuccess(player.getUniqueId());
    port.updateSecret(name, null);
    port.updateEnabled(name, false);
    port.invalidateRecoveryCodes(name);
    port.refreshCache(name);
    player.sendMessage(MessageKey.TWO_FACTOR_DISABLED.get());
    return true;
  }

  public void handleVerifyFailure(ApplicationPlayer player) {
    boolean exceeded =
        port.recordFailure(
            player.getUniqueId(),
            settings.getTwoFactorMaxAttempts(),
            settings.getTwoFactorAttemptWindow() * 1000L);
    if (!exceeded) {
      player.sendMessage(MessageKey.TWO_FACTOR_INVALID_CODE.get());
      return;
    }
    player.sendMessage(MessageKey.TWO_FACTOR_MAX_ATTEMPTS.get());
    port.kickPlayer(player, MessageKey.TWO_FACTOR_MAX_ATTEMPTS.get());
  }

  private void enableTwoFactor(ApplicationPlayer player, String name, String secret) {
    String encrypted;
    try {
      encrypted = port.encryptSecret(secret);
    } catch (Exception e) {
      player.sendMessage(MessageKey.TWO_FACTOR_SECRET_BROKEN.get());
      return;
    }
    port.updateSecret(name, encrypted);
    port.updateEnabled(name, true);
    port.refreshCache(name);
    port.removeRebindRequired(name);
    player.sendMessage(MessageKey.TWO_FACTOR_ENABLED.get());
    port.runAsync(
        () -> {
          try {
            RecoveryCodeGenerator.Generated generated =
                RecoveryCodeGenerator.generate(name, settings.getTwoFactorRecoveryCodeCount());
            port.saveRecoveryCodes(name, generated.getEntries());
            port.runSync(() -> showRecoveryCodes(player, generated.getRawCodes()));
          } catch (RuntimeException e) {
            logger.warning("生成恢复码失败: " + name + " - " + e.getMessage());
          }
        });
  }

  private void sendSecret(ApplicationPlayer player, String secret) {
    String uri = TotpUtil.buildOtpAuthUri(settings.getTwoFactorIssuer(), player.getName(), secret);
    port.sendText(player, MessageKey.TWO_FACTOR_SECRET_SENT.get());
    port.send(
        player,
        Collections.singletonList(
            new MessageLine(
                MessageKey.TWO_FACTOR_SECRET_LABEL.get(secret),
                secret,
                MessageKey.TWO_FACTOR_SECRET_HOVER.get())));
    port.send(
        player,
        Collections.singletonList(
            new MessageLine(
                MessageKey.TWO_FACTOR_URI_LABEL.get(uri),
                uri,
                MessageKey.TWO_FACTOR_URI_HOVER.get())));
    port.sendText(player, MessageKey.TWO_FACTOR_VERIFY_PROMPT.get());
  }

  private void showRecoveryCodes(ApplicationPlayer player, List<String> codes) {
    player.sendMessage(MessageKey.TWO_FACTOR_RECOVERY_WARN.get());
    if (port.isFloodgatePlayer(player)) {
      player.sendMessage(MessageKey.TWO_FACTOR_RECOVERY_BEDROCK.get());
    }
    StringBuilder all = new StringBuilder();
    for (String code : codes) {
      if (all.length() > 0) all.append('\n');
      all.append(code);
    }
    port.send(
        player,
        Collections.singletonList(
            new MessageLine(
                MessageKey.TWO_FACTOR_RECOVERY_COPY_ALL.get(),
                all.toString(),
                MessageKey.TWO_FACTOR_RECOVERY_COPY_ALL_HOVER.get())));
    for (int i = 0; i < codes.size(); i++) {
      final String code = codes.get(i);
      port.runTaskLater(
          () ->
              port.send(
                  player,
                  Collections.singletonList(
                      new MessageLine(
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
