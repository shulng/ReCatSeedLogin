package cc.baka9.catseedlogin.bukkit.config;

import cc.baka9.catseedlogin.common.config.ConfigConstants;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.bukkit.Location;

/**
 * 运行时配置模型。
 *
 * <p>集中保存插件需要频繁读取的配置值，所有写操作通过 {@link #save()} 落盘。相比静态字段，实例可以被显式注入、在测试中替换，也能保证重载时的一致性。
 */
public final class Settings {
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
    ipRegisterCountLimit = configManager.getIpRegisterCountLimit();
    ipCountLimit = configManager.getIpCountLimit();
    spawnLocation = configManager.getBukkitSpawnLocation();
    limitChineseId = configManager.isLimitChineseID();
    bedrockLoginBypass = configManager.isBedrockLoginBypass();
    loginWithSameIp = configManager.isLoginWithSameIP();
    emptyBackpack = configManager.isEmptyBackpack();
    ipTimeout = configManager.getIPTimeout();
    maxLengthId = configManager.getMaxLengthID();
    minLengthId = configManager.getMinLengthID();
    beforeLoginNoDamage = configManager.isBeforeLoginNoDamage();
    reenterInterval = configManager.getReenterInterval();
    afterLoginBack = configManager.isAfterLoginBack();
    canTpSpawnLocation = configManager.isCanTpSpawnLocation();
    commandWhiteList = new CopyOnWriteArrayList<>(configManager.getCommandWhiteList());
    autoKick = configManager.getAutoKick();
    namePattern = configManager.getNamePattern();
    deathStateQuitRecordLocation = configManager.isDeathStateQuitRecordLocation();
    floodgatePrefixProtect = configManager.isFloodgatePrefixProtect();
    loopbackLoginBypass = configManager.isLoopbackLoginBypass();
    beforeLoginAllowChat = configManager.isBeforeLoginAllowChat();
    blindingBeforeLogin = configManager.isBlindingBeforeLogin();
    twoFactorEnabled = configManager.isTwoFactorEnabled();
    twoFactorIssuer = configManager.getTwoFactorIssuer();
    twoFactorDigits = configManager.getTwoFactorDigits();
    twoFactorPeriod = configManager.getTwoFactorPeriod();
    twoFactorRecoveryCodeCount = configManager.getTwoFactorRecoveryCodeCount();
    twoFactorMaxAttempts = configManager.getTwoFactorMaxAttempts();
    twoFactorAttemptWindow = configManager.getTwoFactorAttemptWindow();
    twoFactorPendingTimeout = configManager.getTwoFactorPendingTimeout();
    emailEnabled = configManager.isEmailEnable();
    emailAccount = configManager.getEmailAccount();
    emailPassword = configManager.getEmailPassword();
    emailSmtpHost = configManager.getEmailSmtpHost();
    emailSmtpPort = configManager.getEmailSmtpPort();
    sslAuthVerify = configManager.isSSLAuthVerify();
    fromPersonal = configManager.getFromPersonal();
    proxyEnabled = configManager.isEnable();
    proxyHost = configManager.getProxyHost();
    proxyPort = configManager.getProxyPort();
    proxyAuthKey = configManager.getAuthKey();
    mysql = configManager.isMySQL();
    databaseHost = configManager.getDatabaseHost();
    databasePort = configManager.getDatabasePort();
    databaseName = configManager.getDatabaseName();
    databaseUser = configManager.getDatabaseUser();
    databasePassword = configManager.getDatabasePassword();
  }

  /** 将运行时设置写回 config.yml。 */
  public void save() {
    configManager.setRaw(
        ConfigConstants.Path.SETTINGS_LOGIN_IP_REGISTER_LIMIT, ipRegisterCountLimit);
    configManager.setRaw(ConfigConstants.Path.SETTINGS_LOGIN_IP_COUNT_LIMIT, ipCountLimit);
    configManager.setRaw(ConfigConstants.Path.SETTINGS_ACCOUNT_LIMIT_CHINESE_ID, limitChineseId);
    configManager.setRaw(ConfigConstants.Path.BEDROCK_LOGIN_BYPASS, bedrockLoginBypass);
    configManager.setRaw(ConfigConstants.Path.SETTINGS_LOGIN_SAME_IP_ENABLED, loginWithSameIp);
    configManager.setRaw(ConfigConstants.Path.SETTINGS_BEFORE_LOGIN_EMPTY_BACKPACK, emptyBackpack);
    configManager.setRaw(ConfigConstants.Path.SETTINGS_LOGIN_SAME_IP_TIMEOUT, ipTimeout);
    configManager.setRaw(ConfigConstants.Path.SETTINGS_ACCOUNT_MIN_LENGTH_ID, minLengthId);
    configManager.setRaw(ConfigConstants.Path.SETTINGS_ACCOUNT_MAX_LENGTH_ID, maxLengthId);
    configManager.setRaw(ConfigConstants.Path.SETTINGS_BEFORE_LOGIN_NO_DAMAGE, beforeLoginNoDamage);
    configManager.setRaw(ConfigConstants.Path.SETTINGS_LOGIN_REENTER_INTERVAL, reenterInterval);
    configManager.setRaw(ConfigConstants.Path.SETTINGS_LOGIN_AFTER_LOGIN_BACK, afterLoginBack);
    configManager.setRaw(
        ConfigConstants.Path.SETTINGS_BEFORE_LOGIN_CAN_TP_SPAWN, canTpSpawnLocation);
    configManager.setRaw(ConfigConstants.Path.SETTINGS_BEFORE_LOGIN_AUTO_KICK, autoKick);
    configManager.setRaw(
        ConfigConstants.Path.SETTINGS_LOGIN_DEATH_STATE_QUIT_RECORD, deathStateQuitRecordLocation);
    configManager.setRaw(ConfigConstants.Path.BEDROCK_FLOODGATE_PREFIX, floodgatePrefixProtect);
    configManager.setRaw(ConfigConstants.Path.SETTINGS_ACCOUNT_NAME_PATTERN, namePattern);
    configManager.setRaw(ConfigConstants.Path.SETTINGS_LOGIN_LOOPBACK_BYPASS, loopbackLoginBypass);
    configManager.setRaw(
        ConfigConstants.Path.SETTINGS_BEFORE_LOGIN_ALLOW_CHAT, beforeLoginAllowChat);
    configManager.setRaw(ConfigConstants.Path.SETTINGS_BEFORE_LOGIN_BLINDING, blindingBeforeLogin);
    configManager.setRaw(ConfigConstants.Path.TWO_FACTOR_ENABLED, twoFactorEnabled);
    configManager.setRaw(ConfigConstants.Path.TWO_FACTOR_ISSUER, twoFactorIssuer);
    configManager.setRaw(ConfigConstants.Path.TWO_FACTOR_DIGITS, twoFactorDigits);
    configManager.setRaw(ConfigConstants.Path.TWO_FACTOR_PERIOD, twoFactorPeriod);
    configManager.setRaw(
        ConfigConstants.Path.TWO_FACTOR_RECOVERY_CODE_COUNT, twoFactorRecoveryCodeCount);
    configManager.setRaw(ConfigConstants.Path.TWO_FACTOR_MAX_ATTEMPTS, twoFactorMaxAttempts);
    configManager.setRaw(ConfigConstants.Path.TWO_FACTOR_ATTEMPT_WINDOW, twoFactorAttemptWindow);
    configManager.setRaw(ConfigConstants.Path.TWO_FACTOR_PENDING_TIMEOUT, twoFactorPendingTimeout);
    configManager
        .getMainConfig()
        .set(
            ConfigConstants.Path.SETTINGS_BEFORE_LOGIN_COMMAND_WHITELIST,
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
