package cc.baka9.catseedlogin.bukkit.config;

import cc.baka9.catseedlogin.common.config.BaseConfigManager;
import cc.baka9.catseedlogin.common.config.ConfigConstants;
import cc.baka9.catseedlogin.common.config.ConfigKey;
import cc.baka9.catseedlogin.common.config.ConfigKeys;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;

/**
 * {@link Settings} 的不可变快照。
 *
 * <p>所有字段在构造时从 {@link BaseConfigManager} 一次性读取，之后不再变化。{@link Settings} 只用一个 volatile
 * 引用整体替换快照，重载期间的读请求要么看到完整的旧快照，要么看到完整的新快照。
 */
final class SettingsSnapshot {
  final Object spawnLocation;
  final int ipRegisterCountLimit;
  final int ipCountLimit;
  final boolean limitChineseId;
  final boolean bedrockLoginBypass;
  final boolean loginWithSameIp;
  final boolean emptyBackpack;
  final int ipTimeout;
  final int maxLengthId;
  final int minLengthId;
  final boolean beforeLoginNoDamage;
  final long reenterInterval;
  final boolean afterLoginBack;
  final boolean canTpSpawnLocation;
  final List<Pattern> commandWhiteList;
  final int autoKick;
  final String namePattern;
  final boolean deathStateQuitRecordLocation;
  final boolean floodgatePrefixProtect;
  final boolean loopbackLoginBypass;
  final boolean beforeLoginAllowChat;
  final boolean blindingBeforeLogin;
  final boolean twoFactorEnabled;
  final String twoFactorIssuer;
  final int twoFactorDigits;
  final int twoFactorPeriod;
  final int twoFactorRecoveryCodeCount;
  final int twoFactorMaxAttempts;
  final int twoFactorAttemptWindow;
  final int twoFactorPendingTimeout;
  final boolean emailEnabled;
  final String emailAccount;
  final String emailPassword;
  final String emailSmtpHost;
  final String emailSmtpPort;
  final boolean sslAuthVerify;
  final String fromPersonal;
  final boolean proxyEnabled;
  final String proxyHost;
  final int proxyPort;
  final String proxyAuthKey;
  final boolean mysql;
  final String databaseHost;
  final int databasePort;
  final String databaseName;
  final String databaseUser;
  final String databasePassword;

  SettingsSnapshot(BaseConfigManager configManager, Object spawnLocation) {
    this.spawnLocation = spawnLocation;
    this.ipRegisterCountLimit = configManager.get(ConfigKeys.LOGIN_IP_REGISTER_LIMIT);
    this.ipCountLimit = configManager.get(ConfigKeys.LOGIN_IP_COUNT_LIMIT);
    this.limitChineseId = configManager.get(ConfigKeys.LIMIT_CHINESE_ID);
    this.bedrockLoginBypass = configManager.get(ConfigKeys.BEDROCK_LOGIN_BYPASS);
    this.loginWithSameIp = configManager.get(ConfigKeys.LOGIN_SAME_IP_ENABLED);
    this.emptyBackpack = configManager.get(ConfigKeys.BEFORE_LOGIN_EMPTY_BACKPACK);
    this.ipTimeout = configManager.get(ConfigKeys.LOGIN_SAME_IP_TIMEOUT);
    this.maxLengthId = configManager.get(ConfigKeys.MAX_NAME_LENGTH);
    this.minLengthId = configManager.get(ConfigKeys.MIN_NAME_LENGTH);
    this.beforeLoginNoDamage = configManager.get(ConfigKeys.BEFORE_LOGIN_NO_DAMAGE);
    this.reenterInterval = configManager.get(ConfigKeys.LOGIN_REENTER_INTERVAL);
    this.afterLoginBack = configManager.get(ConfigKeys.LOGIN_AFTER_LOGIN_BACK);
    this.canTpSpawnLocation = configManager.get(ConfigKeys.BEFORE_LOGIN_CAN_TP_SPAWN);
    this.commandWhiteList =
        Collections.unmodifiableList(
            new ArrayList<>(
                ConfigConstants.compilePatterns(
                    configManager.get(ConfigKeys.BEFORE_LOGIN_COMMAND_WHITELIST))));
    this.autoKick = configManager.get(ConfigKeys.BEFORE_LOGIN_AUTO_KICK);
    this.namePattern = configManager.get(ConfigKeys.NAME_PATTERN);
    this.deathStateQuitRecordLocation = configManager.get(ConfigKeys.LOGIN_DEATH_STATE_QUIT_RECORD);
    this.floodgatePrefixProtect = configManager.get(ConfigKeys.BEDROCK_FLOODGATE_PREFIX_PROTECT);
    this.loopbackLoginBypass = configManager.get(ConfigKeys.LOGIN_LOOPBACK_BYPASS);
    this.beforeLoginAllowChat = configManager.get(ConfigKeys.BEFORE_LOGIN_ALLOW_CHAT);
    this.blindingBeforeLogin = configManager.get(ConfigKeys.BEFORE_LOGIN_BLINDING);
    this.twoFactorEnabled = configManager.get(ConfigKeys.TWO_FACTOR_ENABLED);
    this.twoFactorIssuer = configManager.get(ConfigKeys.TWO_FACTOR_ISSUER);
    this.twoFactorDigits = configManager.get(ConfigKeys.TWO_FACTOR_DIGITS);
    this.twoFactorPeriod = configManager.get(ConfigKeys.TWO_FACTOR_PERIOD);
    this.twoFactorRecoveryCodeCount = configManager.get(ConfigKeys.TWO_FACTOR_RECOVERY_CODE_COUNT);
    this.twoFactorMaxAttempts = configManager.get(ConfigKeys.TWO_FACTOR_MAX_ATTEMPTS);
    this.twoFactorAttemptWindow = configManager.get(ConfigKeys.TWO_FACTOR_ATTEMPT_WINDOW);
    this.twoFactorPendingTimeout = configManager.get(ConfigKeys.TWO_FACTOR_PENDING_TIMEOUT);
    this.emailEnabled = configManager.get(ConfigKeys.EMAIL_ENABLED);
    this.emailAccount = configManager.get(ConfigKeys.EMAIL_ACCOUNT);
    this.emailPassword = configManager.get(ConfigKeys.EMAIL_PASSWORD);
    this.emailSmtpHost = configManager.get(ConfigKeys.EMAIL_SMTP_HOST);
    this.emailSmtpPort = configManager.get(ConfigKeys.EMAIL_SMTP_PORT);
    this.sslAuthVerify = configManager.get(ConfigKeys.EMAIL_SSL_AUTH);
    this.fromPersonal = configManager.get(ConfigKeys.EMAIL_FROM_NAME);
    this.proxyEnabled = configManager.get(ConfigKeys.PROXY_ENABLED);
    this.proxyHost = configManager.get(ConfigKeys.PROXY_HOST);
    this.proxyPort = configManager.get(ConfigKeys.PROXY_PORT);
    this.proxyAuthKey = configManager.get(ConfigKeys.PROXY_AUTH_KEY);
    this.mysql = configManager.get(ConfigKeys.DATABASE_MYSQL);
    this.databaseHost = configManager.get(ConfigKeys.DATABASE_HOST);
    this.databasePort = configManager.get(ConfigKeys.DATABASE_PORT);
    this.databaseName = configManager.get(ConfigKeys.DATABASE_NAME);
    this.databaseUser = configManager.get(ConfigKeys.DATABASE_USER);
    this.databasePassword = configManager.get(ConfigKeys.DATABASE_PASSWORD);
  }

  /** 按类型化配置键返回快照中的对应值，供逐键一致性测试使用。 */
  Object valueFor(ConfigKey<?> key) {
    if (key == ConfigKeys.LOGIN_IP_REGISTER_LIMIT) return ipRegisterCountLimit;
    if (key == ConfigKeys.LOGIN_IP_COUNT_LIMIT) return ipCountLimit;
    if (key == ConfigKeys.LIMIT_CHINESE_ID) return limitChineseId;
    if (key == ConfigKeys.BEDROCK_LOGIN_BYPASS) return bedrockLoginBypass;
    if (key == ConfigKeys.LOGIN_SAME_IP_ENABLED) return loginWithSameIp;
    if (key == ConfigKeys.BEFORE_LOGIN_EMPTY_BACKPACK) return emptyBackpack;
    if (key == ConfigKeys.LOGIN_SAME_IP_TIMEOUT) return ipTimeout;
    if (key == ConfigKeys.MAX_NAME_LENGTH) return maxLengthId;
    if (key == ConfigKeys.MIN_NAME_LENGTH) return minLengthId;
    if (key == ConfigKeys.BEFORE_LOGIN_NO_DAMAGE) return beforeLoginNoDamage;
    if (key == ConfigKeys.LOGIN_REENTER_INTERVAL) return reenterInterval;
    if (key == ConfigKeys.LOGIN_AFTER_LOGIN_BACK) return afterLoginBack;
    if (key == ConfigKeys.BEFORE_LOGIN_CAN_TP_SPAWN) return canTpSpawnLocation;
    if (key == ConfigKeys.BEFORE_LOGIN_COMMAND_WHITELIST) {
      List<String> values = new ArrayList<>();
      for (Pattern pattern : commandWhiteList) {
        values.add(pattern.toString());
      }
      return values;
    }
    if (key == ConfigKeys.BEFORE_LOGIN_AUTO_KICK) return autoKick;
    if (key == ConfigKeys.NAME_PATTERN) return namePattern;
    if (key == ConfigKeys.LOGIN_DEATH_STATE_QUIT_RECORD) return deathStateQuitRecordLocation;
    if (key == ConfigKeys.BEDROCK_FLOODGATE_PREFIX_PROTECT) return floodgatePrefixProtect;
    if (key == ConfigKeys.LOGIN_LOOPBACK_BYPASS) return loopbackLoginBypass;
    if (key == ConfigKeys.BEFORE_LOGIN_ALLOW_CHAT) return beforeLoginAllowChat;
    if (key == ConfigKeys.BEFORE_LOGIN_BLINDING) return blindingBeforeLogin;
    if (key == ConfigKeys.TWO_FACTOR_ENABLED) return twoFactorEnabled;
    if (key == ConfigKeys.TWO_FACTOR_ISSUER) return twoFactorIssuer;
    if (key == ConfigKeys.TWO_FACTOR_DIGITS) return twoFactorDigits;
    if (key == ConfigKeys.TWO_FACTOR_PERIOD) return twoFactorPeriod;
    if (key == ConfigKeys.TWO_FACTOR_RECOVERY_CODE_COUNT) return twoFactorRecoveryCodeCount;
    if (key == ConfigKeys.TWO_FACTOR_MAX_ATTEMPTS) return twoFactorMaxAttempts;
    if (key == ConfigKeys.TWO_FACTOR_ATTEMPT_WINDOW) return twoFactorAttemptWindow;
    if (key == ConfigKeys.TWO_FACTOR_PENDING_TIMEOUT) return twoFactorPendingTimeout;
    if (key == ConfigKeys.EMAIL_ENABLED) return emailEnabled;
    if (key == ConfigKeys.EMAIL_ACCOUNT) return emailAccount;
    if (key == ConfigKeys.EMAIL_PASSWORD) return emailPassword;
    if (key == ConfigKeys.EMAIL_SMTP_HOST) return emailSmtpHost;
    if (key == ConfigKeys.EMAIL_SMTP_PORT) return emailSmtpPort;
    if (key == ConfigKeys.EMAIL_SSL_AUTH) return sslAuthVerify;
    if (key == ConfigKeys.EMAIL_FROM_NAME) return fromPersonal;
    if (key == ConfigKeys.PROXY_ENABLED) return proxyEnabled;
    if (key == ConfigKeys.PROXY_HOST) return proxyHost;
    if (key == ConfigKeys.PROXY_PORT) return proxyPort;
    if (key == ConfigKeys.PROXY_AUTH_KEY) return proxyAuthKey;
    if (key == ConfigKeys.DATABASE_MYSQL) return mysql;
    if (key == ConfigKeys.DATABASE_HOST) return databaseHost;
    if (key == ConfigKeys.DATABASE_PORT) return databasePort;
    if (key == ConfigKeys.DATABASE_NAME) return databaseName;
    if (key == ConfigKeys.DATABASE_USER) return databaseUser;
    if (key == ConfigKeys.DATABASE_PASSWORD) return databasePassword;
    return null;
  }
}