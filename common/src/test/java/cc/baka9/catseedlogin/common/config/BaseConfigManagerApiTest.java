package cc.baka9.catseedlogin.common.config;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class BaseConfigManagerApiTest {

  private static final String[] REMOVED_LEGACY_GETTERS = {
      "getIpRegisterCountLimit",
      "getIpCountLimit",
      "isLimitChineseID",
      "isBedrockLoginBypass",
      "isLoginWithSameIP",
      "isEmptyBackpack",
      "getIPTimeout",
      "getMaxLengthID",
      "getMinLengthID",
      "isBeforeLoginNoDamage",
      "getReenterInterval",
      "isAfterLoginBack",
      "isCanTpSpawnLocation",
      "getAutoKick",
      "getNamePattern",
      "isDeathStateQuitRecordLocation",
      "isFloodgatePrefixProtect",
      "isLoopbackLoginBypass",
      "isBeforeLoginAllowChat",
      "isBlindingBeforeLogin",
      "isTwoFactorEnabled",
      "getTwoFactorIssuer",
      "getTwoFactorDigits",
      "getTwoFactorPeriod",
      "getTwoFactorRecoveryCodeCount",
      "getTwoFactorMaxAttempts",
      "getTwoFactorAttemptWindow",
      "getTwoFactorPendingTimeout",
      "getCommandWhiteList",
      "isMySQL",
      "getDatabaseHost",
      "getDatabasePort",
      "getDatabaseName",
      "getDatabaseUser",
      "getDatabasePassword",
      "isEnable",
      "getProxyHost",
      "getProxyPort",
      "getAuthKey",
      "getLoginServerName",
      "isEmailEnable",
      "getEmailAccount",
      "getEmailPassword",
      "getEmailSmtpHost",
      "getEmailSmtpPort",
      "isSSLAuthVerify",
      "getFromPersonal",
  };

  @Test
  void legacyGettersAreRemovedFromBaseConfigManager() {
    assertThrows(
        NoSuchMethodException.class,
        () -> BaseConfigManager.class.getMethod("getMain" + "Config"));
    for (String name : REMOVED_LEGACY_GETTERS) {
      assertThrows(
          NoSuchMethodException.class, () -> BaseConfigManager.class.getMethod(name), name);
    }
  }
}