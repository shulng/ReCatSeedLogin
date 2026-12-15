package cc.baka9.catseedlogin.bukkit.config;

import java.util.List;
import java.util.regex.Pattern;
import org.bukkit.Location;

/**
 * 运行时配置模型。
 *
 * <p>集中保存插件需要频繁读取的配置值。字段与 {@link ConfigKeys} 一一对应：加载时统一按键读取， 保存时统一按键写回，默认值只定义在 {@code ConfigKeys}
 * 中，本类不再重复维护路径与默认值。 所有配置值都保存在一份不可变 {@link SettingsSnapshot} 中，{@link #reload()} 以整包替换的方式发布新快照。
 */
public final class Settings
    implements LoginPolicySettings,
        TwoFactorSettings,
        EmailSettings,
        ProxySettings,
        DatabaseSettings {
  private final BukkitConfigManager configManager;
  private volatile SettingsSnapshot snapshot;

  public Settings(BukkitConfigManager configManager) {
    this.configManager = configManager;
    this.snapshot = loadSnapshot();
  }

  Settings(SettingsSnapshot snapshot) {
    this.configManager = null;
    this.snapshot = snapshot;
  }

  /** 重新读取配置文件并整体替换运行时的不可变快照。 */
  public void reload() {
    configManager.reload();
    this.snapshot = loadSnapshot();
  }

  private SettingsSnapshot loadSnapshot() {
    return new SettingsSnapshot(
        configManager, copyLocation(configManager.getBukkitSpawnLocation()));
  }

  private static Location copyLocation(Location value) {
    return value == null ? null : value.clone();
  }

  public BukkitConfigManager getConfigManager() {
    return configManager;
  }

  @Override
  public int getIpRegisterCountLimit() {
    return snapshot.ipRegisterCountLimit;
  }

  @Override
  public int getIpCountLimit() {
    return snapshot.ipCountLimit;
  }

  @Override
  public Location getSpawnLocation() {
    return copyLocation((Location) snapshot.spawnLocation);
  }

  @Override
  public boolean isLimitChineseId() {
    return snapshot.limitChineseId;
  }

  @Override
  public boolean isBedrockLoginBypass() {
    return snapshot.bedrockLoginBypass;
  }

  @Override
  public boolean isLoginWithSameIp() {
    return snapshot.loginWithSameIp;
  }

  @Override
  public boolean isEmptyBackpack() {
    return snapshot.emptyBackpack;
  }

  @Override
  public int getIpTimeout() {
    return snapshot.ipTimeout;
  }

  @Override
  public int getMaxLengthId() {
    return snapshot.maxLengthId;
  }

  @Override
  public int getMinLengthId() {
    return snapshot.minLengthId;
  }

  @Override
  public boolean isBeforeLoginNoDamage() {
    return snapshot.beforeLoginNoDamage;
  }

  @Override
  public long getReenterInterval() {
    return snapshot.reenterInterval;
  }

  @Override
  public boolean isAfterLoginBack() {
    return snapshot.afterLoginBack;
  }

  @Override
  public boolean isCanTpSpawnLocation() {
    return snapshot.canTpSpawnLocation;
  }

  @Override
  public List<Pattern> getCommandWhiteList() {
    return snapshot.commandWhiteList;
  }

  @Override
  public int getAutoKick() {
    return snapshot.autoKick;
  }

  @Override
  public String getNamePattern() {
    return snapshot.namePattern;
  }

  @Override
  public boolean isDeathStateQuitRecordLocation() {
    return snapshot.deathStateQuitRecordLocation;
  }

  @Override
  public boolean isFloodgatePrefixProtect() {
    return snapshot.floodgatePrefixProtect;
  }

  @Override
  public boolean isLoopbackLoginBypass() {
    return snapshot.loopbackLoginBypass;
  }

  @Override
  public boolean isBeforeLoginAllowChat() {
    return snapshot.beforeLoginAllowChat;
  }

  @Override
  public boolean isBlindingBeforeLogin() {
    return snapshot.blindingBeforeLogin;
  }

  @Override
  public boolean isTwoFactorEnabled() {
    return snapshot.twoFactorEnabled;
  }

  @Override
  public String getTwoFactorIssuer() {
    return snapshot.twoFactorIssuer;
  }

  @Override
  public int getTwoFactorDigits() {
    return snapshot.twoFactorDigits;
  }

  @Override
  public int getTwoFactorPeriod() {
    return snapshot.twoFactorPeriod;
  }

  @Override
  public int getTwoFactorRecoveryCodeCount() {
    return snapshot.twoFactorRecoveryCodeCount;
  }

  @Override
  public int getTwoFactorMaxAttempts() {
    return snapshot.twoFactorMaxAttempts;
  }

  @Override
  public int getTwoFactorAttemptWindow() {
    return snapshot.twoFactorAttemptWindow;
  }

  @Override
  public int getTwoFactorPendingTimeout() {
    return snapshot.twoFactorPendingTimeout;
  }

  @Override
  public boolean isEmailEnabled() {
    return snapshot.emailEnabled;
  }

  @Override
  public String getEmailAccount() {
    return snapshot.emailAccount;
  }

  @Override
  public String getEmailPassword() {
    return snapshot.emailPassword;
  }

  @Override
  public String getEmailSmtpHost() {
    return snapshot.emailSmtpHost;
  }

  @Override
  public String getEmailSmtpPort() {
    return snapshot.emailSmtpPort;
  }

  @Override
  public boolean isSslAuthVerify() {
    return snapshot.sslAuthVerify;
  }

  @Override
  public String getFromPersonal() {
    return snapshot.fromPersonal;
  }

  @Override
  public boolean isProxyEnabled() {
    return snapshot.proxyEnabled;
  }

  @Override
  public String getProxyHost() {
    return snapshot.proxyHost;
  }

  @Override
  public int getProxyPort() {
    return snapshot.proxyPort;
  }

  @Override
  public String getProxyAuthKey() {
    return snapshot.proxyAuthKey;
  }

  @Override
  public boolean isMySql() {
    return snapshot.mysql;
  }

  @Override
  public DatabaseConfig getDatabaseConfig() {
    SettingsSnapshot current = snapshot;
    return new DatabaseConfig(
        current.mysql,
        current.databaseHost,
        current.databasePort,
        current.databaseName,
        current.databaseUser,
        current.databasePassword);
  }
}
