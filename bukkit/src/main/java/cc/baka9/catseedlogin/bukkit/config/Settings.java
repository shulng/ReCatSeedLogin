package cc.baka9.catseedlogin.bukkit.config;

import cc.baka9.catseedlogin.common.config.ConfigConstants;
import cc.baka9.catseedlogin.common.config.ConfigKeys;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.bukkit.Location;

/**
 * 运行时配置模型。
 *
 * <p>集中保存插件需要频繁读取的配置值。字段与 {@link ConfigKeys} 一一对应：加载时统一按键读取， 保存时统一按键写回，默认值只定义在 {@code ConfigKeys}
 * 中，本类不再重复维护路径与默认值。 所有写操作通过 {@link #save()} 落盘；实例可显式注入，便于测试与重载。
 */
public final class Settings
    implements LoginPolicySettings,
        TwoFactorSettings,
        EmailSettings,
        ProxySettings,
        DatabaseSettings {
  private final BukkitConfigManager configManager;

  private volatile int ipRegisterCountLimit;
  private volatile int ipCountLimit;
  private volatile Location spawnLocation;
  private volatile boolean limitChineseId;
  private volatile boolean bedrockLoginBypass;
  private volatile boolean loginWithSameIp;
  private volatile boolean emptyBackpack;
  private volatile int ipTimeout;
  private volatile int maxLengthId;
  private volatile int minLengthId;
  private volatile boolean beforeLoginNoDamage;
  private volatile long reenterInterval;
  private volatile boolean afterLoginBack;
  private volatile boolean canTpSpawnLocation;
  private volatile List<Pattern> commandWhiteList = new CopyOnWriteArrayList<>();
  private volatile int autoKick;
  private volatile String namePattern;
  private volatile boolean deathStateQuitRecordLocation;
  private volatile boolean floodgatePrefixProtect;
  private volatile boolean loopbackLoginBypass;
  private volatile boolean beforeLoginAllowChat;
  private volatile boolean blindingBeforeLogin;
  private volatile boolean twoFactorEnabled;
  private volatile String twoFactorIssuer;
  private volatile int twoFactorDigits;
  private volatile int twoFactorPeriod;
  private volatile int twoFactorRecoveryCodeCount;
  private volatile int twoFactorMaxAttempts;
  private volatile int twoFactorAttemptWindow;
  private volatile int twoFactorPendingTimeout;

  private volatile boolean emailEnabled;
  private volatile String emailAccount;
  private volatile String emailPassword;
  private volatile String emailSmtpHost;
  private volatile String emailSmtpPort;
  private volatile boolean sslAuthVerify;
  private volatile String fromPersonal;

  private volatile boolean proxyEnabled;
  private volatile String proxyHost;
  private volatile int proxyPort;
  private volatile String proxyAuthKey;

  private volatile boolean mysql;
  private volatile String databaseHost;
  private volatile int databasePort;
  private volatile String databaseName;
  private volatile String databaseUser;
  private volatile String databasePassword;

  public Settings(BukkitConfigManager configManager) {
    this.configManager = configManager;
    loadValues();
  }

  /** 重新读取配置文件并刷新全部运行时值。 */
  public void reload() {
    configManager.reload();
    loadValues();
  }

  private void loadValues() {
    ipRegisterCountLimit = configManager.get(ConfigKeys.LOGIN_IP_REGISTER_LIMIT);
    ipCountLimit = configManager.get(ConfigKeys.LOGIN_IP_COUNT_LIMIT);
    spawnLocation = configManager.getBukkitSpawnLocation();
    limitChineseId = configManager.get(ConfigKeys.LIMIT_CHINESE_ID);
    bedrockLoginBypass = configManager.get(ConfigKeys.BEDROCK_LOGIN_BYPASS);
    loginWithSameIp = configManager.get(ConfigKeys.LOGIN_SAME_IP_ENABLED);
    emptyBackpack = configManager.get(ConfigKeys.BEFORE_LOGIN_EMPTY_BACKPACK);
    ipTimeout = configManager.get(ConfigKeys.LOGIN_SAME_IP_TIMEOUT);
    maxLengthId = configManager.get(ConfigKeys.MAX_NAME_LENGTH);
    minLengthId = configManager.get(ConfigKeys.MIN_NAME_LENGTH);
    beforeLoginNoDamage = configManager.get(ConfigKeys.BEFORE_LOGIN_NO_DAMAGE);
    reenterInterval = configManager.get(ConfigKeys.LOGIN_REENTER_INTERVAL);
    afterLoginBack = configManager.get(ConfigKeys.LOGIN_AFTER_LOGIN_BACK);
    canTpSpawnLocation = configManager.get(ConfigKeys.BEFORE_LOGIN_CAN_TP_SPAWN);
    commandWhiteList =
        new CopyOnWriteArrayList<>(
            ConfigConstants.compilePatterns(
                configManager.get(ConfigKeys.BEFORE_LOGIN_COMMAND_WHITELIST)));
    autoKick = configManager.get(ConfigKeys.BEFORE_LOGIN_AUTO_KICK);
    namePattern = configManager.get(ConfigKeys.NAME_PATTERN);
    deathStateQuitRecordLocation = configManager.get(ConfigKeys.LOGIN_DEATH_STATE_QUIT_RECORD);
    floodgatePrefixProtect = configManager.get(ConfigKeys.BEDROCK_FLOODGATE_PREFIX_PROTECT);
    loopbackLoginBypass = configManager.get(ConfigKeys.LOGIN_LOOPBACK_BYPASS);
    beforeLoginAllowChat = configManager.get(ConfigKeys.BEFORE_LOGIN_ALLOW_CHAT);
    blindingBeforeLogin = configManager.get(ConfigKeys.BEFORE_LOGIN_BLINDING);
    twoFactorEnabled = configManager.get(ConfigKeys.TWO_FACTOR_ENABLED);
    twoFactorIssuer = configManager.get(ConfigKeys.TWO_FACTOR_ISSUER);
    twoFactorDigits = configManager.get(ConfigKeys.TWO_FACTOR_DIGITS);
    twoFactorPeriod = configManager.get(ConfigKeys.TWO_FACTOR_PERIOD);
    twoFactorRecoveryCodeCount = configManager.get(ConfigKeys.TWO_FACTOR_RECOVERY_CODE_COUNT);
    twoFactorMaxAttempts = configManager.get(ConfigKeys.TWO_FACTOR_MAX_ATTEMPTS);
    twoFactorAttemptWindow = configManager.get(ConfigKeys.TWO_FACTOR_ATTEMPT_WINDOW);
    twoFactorPendingTimeout = configManager.get(ConfigKeys.TWO_FACTOR_PENDING_TIMEOUT);
    emailEnabled = configManager.get(ConfigKeys.EMAIL_ENABLED);
    emailAccount = configManager.get(ConfigKeys.EMAIL_ACCOUNT);
    emailPassword = configManager.get(ConfigKeys.EMAIL_PASSWORD);
    emailSmtpHost = configManager.get(ConfigKeys.EMAIL_SMTP_HOST);
    emailSmtpPort = configManager.get(ConfigKeys.EMAIL_SMTP_PORT);
    sslAuthVerify = configManager.get(ConfigKeys.EMAIL_SSL_AUTH);
    fromPersonal = configManager.get(ConfigKeys.EMAIL_FROM_NAME);
    proxyEnabled = configManager.get(ConfigKeys.PROXY_ENABLED);
    proxyHost = configManager.get(ConfigKeys.PROXY_HOST);
    proxyPort = configManager.get(ConfigKeys.PROXY_PORT);
    proxyAuthKey = configManager.get(ConfigKeys.PROXY_AUTH_KEY);
    mysql = configManager.get(ConfigKeys.DATABASE_MYSQL);
    databaseHost = configManager.get(ConfigKeys.DATABASE_HOST);
    databasePort = configManager.get(ConfigKeys.DATABASE_PORT);
    databaseName = configManager.get(ConfigKeys.DATABASE_NAME);
    databaseUser = configManager.get(ConfigKeys.DATABASE_USER);
    databasePassword = configManager.get(ConfigKeys.DATABASE_PASSWORD);
  }

  /** 将运行时设置写回 config.yml。 */
  public void save() {
    configManager.setRaw(ConfigKeys.LOGIN_IP_REGISTER_LIMIT, ipRegisterCountLimit);
    configManager.setRaw(ConfigKeys.LOGIN_IP_COUNT_LIMIT, ipCountLimit);
    configManager.setRaw(ConfigKeys.LIMIT_CHINESE_ID, limitChineseId);
    configManager.setRaw(ConfigKeys.BEDROCK_LOGIN_BYPASS, bedrockLoginBypass);
    configManager.setRaw(ConfigKeys.LOGIN_SAME_IP_ENABLED, loginWithSameIp);
    configManager.setRaw(ConfigKeys.BEFORE_LOGIN_EMPTY_BACKPACK, emptyBackpack);
    configManager.setRaw(ConfigKeys.LOGIN_SAME_IP_TIMEOUT, ipTimeout);
    configManager.setRaw(ConfigKeys.MIN_NAME_LENGTH, minLengthId);
    configManager.setRaw(ConfigKeys.MAX_NAME_LENGTH, maxLengthId);
    configManager.setRaw(ConfigKeys.BEFORE_LOGIN_NO_DAMAGE, beforeLoginNoDamage);
    configManager.setRaw(ConfigKeys.LOGIN_REENTER_INTERVAL, reenterInterval);
    configManager.setRaw(ConfigKeys.LOGIN_AFTER_LOGIN_BACK, afterLoginBack);
    configManager.setRaw(ConfigKeys.BEFORE_LOGIN_CAN_TP_SPAWN, canTpSpawnLocation);
    configManager.setRaw(ConfigKeys.BEFORE_LOGIN_AUTO_KICK, autoKick);
    configManager.setRaw(ConfigKeys.LOGIN_DEATH_STATE_QUIT_RECORD, deathStateQuitRecordLocation);
    configManager.setRaw(ConfigKeys.BEDROCK_FLOODGATE_PREFIX_PROTECT, floodgatePrefixProtect);
    configManager.setRaw(ConfigKeys.NAME_PATTERN, namePattern);
    configManager.setRaw(ConfigKeys.LOGIN_LOOPBACK_BYPASS, loopbackLoginBypass);
    configManager.setRaw(ConfigKeys.BEFORE_LOGIN_ALLOW_CHAT, beforeLoginAllowChat);
    configManager.setRaw(ConfigKeys.BEFORE_LOGIN_BLINDING, blindingBeforeLogin);
    configManager.setRaw(ConfigKeys.TWO_FACTOR_ENABLED, twoFactorEnabled);
    configManager.setRaw(ConfigKeys.TWO_FACTOR_ISSUER, twoFactorIssuer);
    configManager.setRaw(ConfigKeys.TWO_FACTOR_DIGITS, twoFactorDigits);
    configManager.setRaw(ConfigKeys.TWO_FACTOR_PERIOD, twoFactorPeriod);
    configManager.setRaw(ConfigKeys.TWO_FACTOR_RECOVERY_CODE_COUNT, twoFactorRecoveryCodeCount);
    configManager.setRaw(ConfigKeys.TWO_FACTOR_MAX_ATTEMPTS, twoFactorMaxAttempts);
    configManager.setRaw(ConfigKeys.TWO_FACTOR_ATTEMPT_WINDOW, twoFactorAttemptWindow);
    configManager.setRaw(ConfigKeys.TWO_FACTOR_PENDING_TIMEOUT, twoFactorPendingTimeout);
    configManager.setRaw(
        ConfigKeys.BEFORE_LOGIN_COMMAND_WHITELIST,
        commandWhiteList.stream().map(Pattern::toString).collect(Collectors.toList()));
    if (spawnLocation != null) {
      configManager.setSpawnLocationRaw(spawnLocation);
    }
    configManager.saveConfig("config.yml");
  }

  public int getIpRegisterCountLimit() {
    return ipRegisterCountLimit;
  }

  public void setIpRegisterCountLimit(int value) {
    ipRegisterCountLimit = value;
  }

  public int getIpCountLimit() {
    return ipCountLimit;
  }

  public void setIpCountLimit(int value) {
    ipCountLimit = value;
  }

  public Location getSpawnLocation() {
    return spawnLocation;
  }

  public void setSpawnLocation(Location value) {
    spawnLocation = value;
  }

  public boolean isLimitChineseId() {
    return limitChineseId;
  }

  public void setLimitChineseId(boolean value) {
    limitChineseId = value;
  }

  public boolean isBedrockLoginBypass() {
    return bedrockLoginBypass;
  }

  public void setBedrockLoginBypass(boolean value) {
    bedrockLoginBypass = value;
  }

  public boolean isLoginWithSameIp() {
    return loginWithSameIp;
  }

  public void setLoginWithSameIp(boolean value) {
    loginWithSameIp = value;
  }

  public boolean isEmptyBackpack() {
    return emptyBackpack;
  }

  public int getIpTimeout() {
    return ipTimeout;
  }

  public int getMaxLengthId() {
    return maxLengthId;
  }

  public int getMinLengthId() {
    return minLengthId;
  }

  public void setMinLengthId(int value) {
    minLengthId = value;
  }

  public void setMaxLengthId(int value) {
    maxLengthId = value;
  }

  public boolean isBeforeLoginNoDamage() {
    return beforeLoginNoDamage;
  }

  public void setBeforeLoginNoDamage(boolean value) {
    beforeLoginNoDamage = value;
  }

  public long getReenterInterval() {
    return reenterInterval;
  }

  public void setReenterInterval(long value) {
    reenterInterval = value;
  }

  public boolean isAfterLoginBack() {
    return afterLoginBack;
  }

  public void setAfterLoginBack(boolean value) {
    afterLoginBack = value;
  }

  public boolean isCanTpSpawnLocation() {
    return canTpSpawnLocation;
  }

  public void setCanTpSpawnLocation(boolean value) {
    canTpSpawnLocation = value;
  }

  public List<Pattern> getCommandWhiteList() {
    return commandWhiteList;
  }

  public int getAutoKick() {
    return autoKick;
  }

  public void setAutoKick(int value) {
    autoKick = value;
  }

  public String getNamePattern() {
    return namePattern;
  }

  public boolean isDeathStateQuitRecordLocation() {
    return deathStateQuitRecordLocation;
  }

  public void setDeathStateQuitRecordLocation(boolean value) {
    deathStateQuitRecordLocation = value;
  }

  public boolean isFloodgatePrefixProtect() {
    return floodgatePrefixProtect;
  }

  public boolean isLoopbackLoginBypass() {
    return loopbackLoginBypass;
  }

  public void setLoopbackLoginBypass(boolean value) {
    loopbackLoginBypass = value;
  }

  public boolean isBeforeLoginAllowChat() {
    return beforeLoginAllowChat;
  }

  public void setBeforeLoginAllowChat(boolean value) {
    beforeLoginAllowChat = value;
  }

  public boolean isBlindingBeforeLogin() {
    return blindingBeforeLogin;
  }

  public void setBlindingBeforeLogin(boolean value) {
    blindingBeforeLogin = value;
  }

  public boolean isTwoFactorEnabled() {
    return twoFactorEnabled;
  }

  public String getTwoFactorIssuer() {
    return twoFactorIssuer;
  }

  public int getTwoFactorDigits() {
    return twoFactorDigits;
  }

  public int getTwoFactorPeriod() {
    return twoFactorPeriod;
  }

  public int getTwoFactorRecoveryCodeCount() {
    return twoFactorRecoveryCodeCount;
  }

  public int getTwoFactorMaxAttempts() {
    return twoFactorMaxAttempts;
  }

  public int getTwoFactorAttemptWindow() {
    return twoFactorAttemptWindow;
  }

  public int getTwoFactorPendingTimeout() {
    return twoFactorPendingTimeout;
  }

  public boolean isEmailEnabled() {
    return emailEnabled;
  }

  public String getEmailAccount() {
    return emailAccount;
  }

  public String getEmailPassword() {
    return emailPassword;
  }

  public String getEmailSmtpHost() {
    return emailSmtpHost;
  }

  public String getEmailSmtpPort() {
    return emailSmtpPort;
  }

  public boolean isSslAuthVerify() {
    return sslAuthVerify;
  }

  public String getFromPersonal() {
    return fromPersonal;
  }

  public boolean isProxyEnabled() {
    return proxyEnabled;
  }

  public String getProxyHost() {
    return proxyHost;
  }

  public int getProxyPort() {
    return proxyPort;
  }

  public String getProxyAuthKey() {
    return proxyAuthKey;
  }

  public boolean isMySql() {
    return mysql;
  }

  public DatabaseConfig getDatabaseConfig() {
    return new DatabaseConfig(
        mysql, databaseHost, databasePort, databaseName, databaseUser, databasePassword);
  }
}
