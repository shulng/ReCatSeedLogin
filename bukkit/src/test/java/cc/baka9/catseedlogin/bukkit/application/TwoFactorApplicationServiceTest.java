package cc.baka9.catseedlogin.bukkit.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.bukkit.config.TwoFactorSettings;
import cc.baka9.catseedlogin.bukkit.testing.TestMessages;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.model.MessageLine;
import cc.baka9.catseedlogin.common.model.TotpRecoveryCode;
import cc.baka9.catseedlogin.common.util.TotpUtil;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class TwoFactorApplicationServiceTest {
  private static final String NAME = "Alice";
  private static final String SECRET = "JBSWY3DPEHPK3PXPJBSWY3DPEHPK3PXP";
  private static final String ENCRYPTED = "ENC:" + SECRET;

  private static String codeNow(String secret) {
    return TotpUtil.generateCode(secret, System.currentTimeMillis());
  }

  private static TwoFactorApplicationService service(FakePort port) {
    return service(new FakeSettings(), port);
  }

  private static TwoFactorApplicationService service(FakeSettings settings, FakePort port) {
    return new TwoFactorApplicationService(
        settings, port, Logger.getLogger("two-factor-test"), TestMessages::resolve);
  }

  private static LoginPlayer enabledAccount() {
    LoginPlayer account = new LoginPlayer(NAME, "x");
    account.setTotpEnabled(true);
    account.setTotpSecret(ENCRYPTED);
    return account;
  }

  @Test
  void requiresTwoFactorOnlyWhenGloballyEnabledAndAccountEnabled() {
    FakeSettings settings = new FakeSettings();
    LoginPlayer account = new LoginPlayer(NAME, "x");
    account.setTotpEnabled(true);
    TwoFactorApplicationService service = service(settings, new FakePort());

    assertTrue(service.requiresTwoFactor(account));
    account.setTotpEnabled(false);
    assertFalse(service.requiresTwoFactor(account));
    account.setTotpEnabled(true);
    settings.enabled = false;
    assertFalse(service.requiresTwoFactor(account));
  }

  @Test
  void enableRejectsGlobalDisabled() {
    FakeSettings settings = new FakeSettings();
    settings.enabled = false;
    FakeApplicationPlayer player = new FakeApplicationPlayer(NAME);

    assertTrue(service(settings, new FakePort()).enable(player));

    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.TWO_FACTOR_DISABLED_GLOBAL)),
        player.messages);
  }

  @Test
  void enableRequiresLoggedInCachedAccount() {
    FakeApplicationPlayer player = new FakeApplicationPlayer(NAME);
    FakePort port = new FakePort();
    port.login = false;
    assertTrue(service(port).enable(player));
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.TWO_FACTOR_NEED_LOGIN)), player.messages);

    FakeApplicationPlayer player2 = new FakeApplicationPlayer(NAME);
    FakePort port2 = new FakePort();
    assertTrue(service(port2).enable(player2));
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.TWO_FACTOR_NEED_LOGIN)), player2.messages);
  }

  @Test
  void enableRejectsAlreadyEnabledAccount() {
    FakeApplicationPlayer player = new FakeApplicationPlayer(NAME);
    FakePort port = new FakePort();
    port.cachedAccount = enabledAccount();

    assertTrue(service(port).enable(player));

    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.TWO_FACTOR_ALREADY_ENABLED)),
        player.messages);
    assertEquals(0, port.putBindCalls);
  }

  @Test
  void enableStoresPendingBindAndSendsSecret() {
    FakeApplicationPlayer player = new FakeApplicationPlayer(NAME);
    FakePort port = new FakePort();
    port.cachedAccount = new LoginPlayer(NAME, "x");

    assertTrue(service(port).enable(player));

    assertNotNull(port.pendingBind);
    assertEquals(1, port.putBindCalls);
    assertEquals(NAME, port.putBindName);
    assertEquals(port.pendingBind, port.putBindSecret);
    assertEquals(
        Arrays.asList(
            TestMessages.resolve(MessageKey.TWO_FACTOR_SECRET_SENT),
            TestMessages.resolve(MessageKey.TWO_FACTOR_VERIFY_PROMPT)),
        port.sentTexts);
    assertEquals(2, port.sentLines.size());
    assertEquals(
        TestMessages.resolve(MessageKey.TWO_FACTOR_SECRET_LABEL, port.pendingBind),
        port.sentLines.get(0).getText());
    assertEquals(port.pendingBind, port.sentLines.get(0).getCopyText());
    assertEquals(
        TestMessages.resolve(MessageKey.TWO_FACTOR_SECRET_HOVER),
        port.sentLines.get(0).getHoverText());
    assertEquals(
        TestMessages.resolve(
            MessageKey.TWO_FACTOR_URI_LABEL,
            TotpUtil.buildOtpAuthUri(port.settingsIssuer, NAME, port.pendingBind)),
        port.sentLines.get(1).getText());
    assertEquals(0, port.secretUpdates.size());
  }

  @Test
  void verifyBindSuccessEnablesTwoFactorAndShowsRecoveryCodes() {
    FakeSettings settings = new FakeSettings();
    settings.recoveryCodeCount = 2;
    FakePort port = new FakePort();
    port.pendingBind = SECRET;
    FakeApplicationPlayer player = new FakeApplicationPlayer(NAME);

    assertTrue(service(settings, port).verify(player, codeNow(SECRET)));

    assertEquals(Arrays.asList(player.getUniqueId()), port.successUuids);
    assertEquals(Arrays.asList(NAME), port.removedPendingBinds);
    assertEquals(Arrays.asList(NAME + "=" + ENCRYPTED), port.secretUpdates);
    assertEquals(Arrays.asList(true), port.enabledUpdates);
    assertEquals(Arrays.asList(NAME), port.refreshed);
    assertEquals(Arrays.asList(NAME), port.removedRebindNames);
    assertTrue(player.messages.contains(TestMessages.resolve(MessageKey.TWO_FACTOR_ENABLED)));
    assertTrue(player.messages.contains(TestMessages.resolve(MessageKey.TWO_FACTOR_RECOVERY_WARN)));
    assertEquals(1, port.savedRecoveryCodes.size());
    assertEquals(2, port.savedRecoveryCodes.get(0).size());
    assertEquals(Arrays.asList(3L, 6L), port.laterDelays);
    assertTrue(
        port.sentLines.stream()
            .anyMatch(line -> line.getCopyText() != null && line.getCopyText().contains("\n")));
    assertEquals(0, port.recordFailureCalls);
  }

  @Test
  void verifyBindInvalidCodeRecordsFailureAndKeepsPendingBind() {
    FakePort port = new FakePort();
    port.pendingBind = SECRET;
    FakeApplicationPlayer player = new FakeApplicationPlayer(NAME);

    assertTrue(service(port).verify(player, "not-a-code"));

    assertEquals(1, port.recordFailureCalls);
    assertEquals(player.getUniqueId(), port.lastFailureUuid);
    assertEquals(3, port.lastMaxAttempts);
    assertEquals(60_000L, port.lastWindowMillis);
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.TWO_FACTOR_INVALID_CODE)), player.messages);
    assertEquals(SECRET, port.pendingBind);
    assertEquals(0, port.secretUpdates.size());
  }

  @Test
  void verifyBindFailureKicksWhenAttemptLimitExceeded() {
    FakePort port = new FakePort();
    port.pendingBind = SECRET;
    port.recordFailureResult = true;
    FakeApplicationPlayer player = new FakeApplicationPlayer(NAME);

    assertTrue(service(port).verify(player, "not-a-code"));

    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.TWO_FACTOR_MAX_ATTEMPTS)), player.messages);
    assertSame(player, port.kickedPlayers.get(0));
    assertEquals(
        TestMessages.resolve(MessageKey.TWO_FACTOR_MAX_ATTEMPTS), port.kickMessages.get(0));
  }

  @Test
  void verifyLoginSuccessCompletesLogin() {
    FakePort port = new FakePort();
    LoginPlayer pending = enabledAccount();
    port.pendingLogin = pending;
    FakeApplicationPlayer player = new FakeApplicationPlayer(NAME);

    assertTrue(service(port).verify(player, codeNow(SECRET)));

    assertEquals(1, port.completeLoginCalls);
    assertSame(player, port.completedPlayer);
    assertSame(pending, port.completedLogin);
    assertEquals(Arrays.asList(player.getUniqueId()), port.successUuids);
    assertEquals(Arrays.asList(NAME), port.removedPendingLogins);
    assertEquals(0, port.secretUpdates.size());
  }

  @Test
  void verifyLoginWithBrokenSecretClearsPendingLogin() {
    FakePort port = new FakePort();
    port.pendingLogin = enabledAccount();
    port.decryptReturnsNull = true;
    FakeApplicationPlayer player = new FakeApplicationPlayer(NAME);

    assertTrue(service(port).verify(player, "123456"));

    assertEquals(Arrays.asList(NAME), port.removedPendingLogins);
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.TWO_FACTOR_SECRET_BROKEN)), player.messages);
    assertEquals(0, port.recordFailureCalls);
  }

  @Test
  void verifyWithoutPendingStateRejects() {
    FakeApplicationPlayer player = new FakeApplicationPlayer(NAME);
    assertTrue(service(new FakePort()).verify(player, "123456"));
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.TWO_FACTOR_NO_PENDING)), player.messages);
  }

  @Test
  void recoverRunsLookupAsyncAndFinishesSync() {
    FakePort port = new FakePort();
    LoginPlayer pending = enabledAccount();
    port.pendingLogin = pending;
    port.unusedRecoveryCode = new TotpRecoveryCode(NAME, "hash-1", null);
    port.deferAsync = true;
    port.deferSync = true;
    FakeApplicationPlayer player = new FakeApplicationPlayer(NAME);

    assertTrue(service(port).recover(player, "code-1"));
    assertEquals(1, port.asyncCalls);
    assertEquals(0, port.findUnusedCalls);

    port.runNextAsync();
    assertEquals(1, port.findUnusedCalls);
    assertEquals(1, port.syncCalls);
    assertEquals(0, port.markedRecoveryCodes.size());

    port.runNextSync();
    assertEquals(Arrays.asList("hash-1"), port.markedRecoveryCodes);
    assertEquals(Arrays.asList(NAME), port.invalidatedNames);
    assertEquals(Arrays.asList(NAME + "=null"), port.secretUpdates);
    assertEquals(Arrays.asList(false), port.enabledUpdates);
    assertEquals(Arrays.asList(NAME), port.refreshed);
    assertEquals(Arrays.asList(player.getUniqueId()), port.successUuids);
    assertEquals(Arrays.asList(NAME), port.removedPendingLogins);
    assertEquals(Arrays.asList(NAME), port.setRebindNames);
    assertSame(pending, port.completedLogin);
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.TWO_FACTOR_RECOVER_SUCCESS)),
        player.messages);
  }

  @Test
  void recoverWithoutPendingLoginRejects() {
    FakeApplicationPlayer player = new FakeApplicationPlayer(NAME);
    assertTrue(service(new FakePort()).recover(player, "code-1"));
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.TWO_FACTOR_RECOVER_NOT_PENDING)),
        player.messages);
  }

  @Test
  void recoverUnknownCodeRecordsFailure() {
    FakePort port = new FakePort();
    port.pendingLogin = enabledAccount();
    FakeApplicationPlayer player = new FakeApplicationPlayer(NAME);

    assertTrue(service(port).recover(player, "code-1"));

    assertEquals(1, port.recordFailureCalls);
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.TWO_FACTOR_INVALID_CODE)), player.messages);
  }

  @Test
  void disableSuccessClearsSecretAndRecoveryCodes() {
    FakePort port = new FakePort();
    port.cachedAccount = enabledAccount();
    FakeApplicationPlayer player = new FakeApplicationPlayer(NAME);

    assertTrue(service(port).disable(player, codeNow(SECRET)));

    assertEquals(Arrays.asList(player.getUniqueId()), port.successUuids);
    assertEquals(Arrays.asList(NAME + "=null"), port.secretUpdates);
    assertEquals(Arrays.asList(false), port.enabledUpdates);
    assertEquals(Arrays.asList(NAME), port.invalidatedNames);
    assertEquals(Arrays.asList(NAME), port.refreshed);
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.TWO_FACTOR_DISABLED)), player.messages);
  }

  @Test
  void disableRejectsNotLoggedInOrNotEnabled() {
    FakeApplicationPlayer player = new FakeApplicationPlayer(NAME);
    FakePort port = new FakePort();
    port.login = false;
    assertTrue(service(port).disable(player, "123456"));
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.TWO_FACTOR_NEED_LOGIN)), player.messages);

    FakeApplicationPlayer player2 = new FakeApplicationPlayer(NAME);
    FakePort port2 = new FakePort();
    port2.cachedAccount = new LoginPlayer(NAME, "x");
    assertTrue(service(port2).disable(player2, "123456"));
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.TWO_FACTOR_NOT_ENABLED)), player2.messages);
  }

  @Test
  void disableRejectsBrokenSecretAndInvalidCode() {
    FakeApplicationPlayer player = new FakeApplicationPlayer(NAME);
    FakePort port = new FakePort();
    port.cachedAccount = enabledAccount();
    port.decryptReturnsNull = true;
    assertTrue(service(port).disable(player, "123456"));
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.TWO_FACTOR_SECRET_BROKEN)), player.messages);

    FakeApplicationPlayer player2 = new FakeApplicationPlayer(NAME);
    FakePort port2 = new FakePort();
    port2.cachedAccount = enabledAccount();
    assertTrue(service(port2).disable(player2, "not-a-code"));
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.TWO_FACTOR_INVALID_CODE)), player2.messages);
    assertEquals(1, port2.recordFailureCalls);
    assertEquals(0, port2.secretUpdates.size());
  }

  private static final class FakeSettings implements TwoFactorSettings {
    boolean enabled = true;
    String issuer = "CatSeedTest";
    int digits = 6;
    int period = 30;
    int recoveryCodeCount = 2;
    int maxAttempts = 3;
    int attemptWindow = 60;
    int pendingTimeout = 300;

    @Override
    public boolean isTwoFactorEnabled() {
      return enabled;
    }

    @Override
    public String getTwoFactorIssuer() {
      return issuer;
    }

    @Override
    public int getTwoFactorDigits() {
      return digits;
    }

    @Override
    public int getTwoFactorPeriod() {
      return period;
    }

    @Override
    public int getTwoFactorRecoveryCodeCount() {
      return recoveryCodeCount;
    }

    @Override
    public int getTwoFactorMaxAttempts() {
      return maxAttempts;
    }

    @Override
    public int getTwoFactorAttemptWindow() {
      return attemptWindow;
    }

    @Override
    public int getTwoFactorPendingTimeout() {
      return pendingTimeout;
    }
  }

  private static final class FakePort implements TwoFactorApplicationService.Port {
    boolean login = true;
    LoginPlayer cachedAccount;
    String pendingBind;
    LoginPlayer pendingLogin;
    boolean floodgate;
    boolean recordFailureResult;
    boolean encryptThrows;
    boolean decryptReturnsNull;
    boolean deferAsync;
    boolean deferSync;
    TotpRecoveryCode unusedRecoveryCode;
    int putBindCalls;
    String putBindName;
    String putBindSecret;
    int findUnusedCalls;
    int recordFailureCalls;
    UUID lastFailureUuid;
    int lastMaxAttempts;
    long lastWindowMillis;
    int asyncCalls;
    int syncCalls;
    int completeLoginCalls;
    ApplicationPlayer completedPlayer;
    LoginPlayer completedLogin;
    final String settingsIssuer = "CatSeedTest";
    final List<String> removedPendingBinds = new ArrayList<>();
    final List<String> removedPendingLogins = new ArrayList<>();
    final List<String> setRebindNames = new ArrayList<>();
    final List<String> removedRebindNames = new ArrayList<>();
    final List<UUID> successUuids = new ArrayList<>();
    final List<String> secretUpdates = new ArrayList<>();
    final List<Boolean> enabledUpdates = new ArrayList<>();
    final List<List<TotpRecoveryCode>> savedRecoveryCodes = new ArrayList<>();
    final List<String> markedRecoveryCodes = new ArrayList<>();
    final List<String> invalidatedNames = new ArrayList<>();
    final List<String> refreshed = new ArrayList<>();
    final List<Long> laterDelays = new ArrayList<>();
    final List<ApplicationPlayer> kickedPlayers = new ArrayList<>();
    final List<String> kickMessages = new ArrayList<>();
    final List<MessageLine> sentLines = new ArrayList<>();
    final List<String> sentTexts = new ArrayList<>();
    final ArrayDeque<Runnable> asyncQueue = new ArrayDeque<>();
    final ArrayDeque<Runnable> syncQueue = new ArrayDeque<>();

    @Override
    public boolean isLogin(String name) {
      return login;
    }

    @Override
    public LoginPlayer findCachedAccount(String name) {
      return cachedAccount;
    }

    @Override
    public void completeLogin(ApplicationPlayer player, LoginPlayer loginPlayer) {
      completeLoginCalls++;
      completedPlayer = player;
      completedLogin = loginPlayer;
    }

    @Override
    public boolean isFloodgatePlayer(ApplicationPlayer player) {
      return floodgate;
    }

    @Override
    public String getPendingBind(String name) {
      return pendingBind;
    }

    @Override
    public void putPendingBind(String name, String secret) {
      putBindCalls++;
      putBindName = name;
      putBindSecret = secret;
      pendingBind = secret;
    }

    @Override
    public void removePendingBind(String name) {
      removedPendingBinds.add(name);
      pendingBind = null;
    }

    @Override
    public LoginPlayer getPendingLogin(String name) {
      return pendingLogin;
    }

    @Override
    public void removePendingLogin(String name) {
      removedPendingLogins.add(name);
      pendingLogin = null;
    }

    @Override
    public void setRebindRequired(String name) {
      setRebindNames.add(name);
    }

    @Override
    public void removeRebindRequired(String name) {
      removedRebindNames.add(name);
    }

    @Override
    public void recordSuccess(UUID uniqueId) {
      successUuids.add(uniqueId);
    }

    @Override
    public boolean recordFailure(UUID uniqueId, int maxAttempts, long windowMillis) {
      recordFailureCalls++;
      lastFailureUuid = uniqueId;
      lastMaxAttempts = maxAttempts;
      lastWindowMillis = windowMillis;
      return recordFailureResult;
    }

    @Override
    public String encryptSecret(String secret) throws Exception {
      if (encryptThrows) throw new Exception("broken");
      return "ENC:" + secret;
    }

    @Override
    public String decryptSecret(String encrypted) {
      if (decryptReturnsNull || encrypted == null) return null;
      return encrypted.startsWith("ENC:") ? encrypted.substring(4) : encrypted;
    }

    @Override
    public void updateSecret(String name, String secret) {
      secretUpdates.add(name + "=" + secret);
    }

    @Override
    public void updateEnabled(String name, boolean enabled) {
      enabledUpdates.add(enabled);
    }

    @Override
    public void saveRecoveryCodes(String name, List<TotpRecoveryCode> codes) {
      savedRecoveryCodes.add(new ArrayList<>(codes));
    }

    @Override
    public TotpRecoveryCode findUnusedRecoveryCode(String name, String code) {
      findUnusedCalls++;
      return unusedRecoveryCode;
    }

    @Override
    public void markRecoveryCodeUsed(String name, String codeHash) {
      markedRecoveryCodes.add(codeHash);
    }

    @Override
    public void invalidateRecoveryCodes(String name) {
      invalidatedNames.add(name);
    }

    @Override
    public void refreshCache(String name) {
      refreshed.add(name);
    }

    @Override
    public void runAsync(Runnable task) {
      asyncCalls++;
      if (deferAsync) asyncQueue.add(task);
      else task.run();
    }

    @Override
    public void runSync(Runnable task) {
      syncCalls++;
      if (deferSync) syncQueue.add(task);
      else task.run();
    }

    @Override
    public void runTaskLater(Runnable task, long delay) {
      laterDelays.add(delay);
    }

    @Override
    public void kickPlayer(ApplicationPlayer player, String message) {
      kickedPlayers.add(player);
      kickMessages.add(message);
    }

    @Override
    public void send(ApplicationPlayer player, List<MessageLine> lines) {
      sentLines.addAll(lines);
    }

    @Override
    public void sendText(ApplicationPlayer player, String text) {
      sentTexts.add(text);
    }

    void runNextAsync() {
      asyncQueue.poll().run();
    }

    void runNextSync() {
      syncQueue.poll().run();
    }
  }
}
