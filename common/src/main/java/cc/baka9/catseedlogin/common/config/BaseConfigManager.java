package cc.baka9.catseedlogin.common.config;

import cc.baka9.catseedlogin.common.i18n.I18n;
import java.io.File;
import java.io.InputStream;
import java.util.List;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * 配置文件管理基类。
 *
 * <p>配置项以 {@link ConfigKeys} 中的 {@link ConfigKey} 为唯一事实来源：读取通过 {@link #get(ConfigKey)}， 写入通过 {@link
 * #set(ConfigKey, Object)} / {@link #setRaw(ConfigKey, Object)}。为兼容既有调用方保留的 具名 getter 只是 {@code
 * get(ConfigKeys.X)} 的薄委托，不再持有默认值。
 */
public abstract class BaseConfigManager {

  private static final Logger LOGGER = Logger.getLogger(BaseConfigManager.class.getName());
  protected File dataFolder;
  protected I18n i18n;
  protected YamlConfiguration mainConfig;

  protected void initConfig(File dataFolder, String configFileName) {
    this.dataFolder = dataFolder;
    if (!dataFolder.exists()) {
      dataFolder.mkdirs();
    }
    createDefaultConfig(configFileName);
    mainConfig = getConfig(configFileName);
    i18n = new I18n(dataFolder, this::getResource);
    i18n.setLocale(get(ConfigKeys.LANGUAGE));
  }

  public abstract InputStream getResource(String name);

  public YamlConfiguration getConfig(String name) {
    String fileName = name.endsWith(".yml") ? name : name + ".yml";
    File file = new File(dataFolder, fileName);
    YamlConfiguration config = YamlConfiguration.loadConfiguration(file);

    try (InputStream defaultStream = getResource(fileName)) {
      if (defaultStream != null) {
        YamlConfiguration defaultConfig = new YamlConfiguration(null);
        defaultConfig.loadFromResource(defaultStream);
        boolean changed = mergeDefaults(config, defaultConfig);
        if ("config.yml".equals(fileName) && ConfigMigration.migrate(config)) {
          changed = true;
        }
        if (changed) {
          try {
            config.save();
          } catch (Exception e) {
            LOGGER.log(Level.WARNING, "Failed to save merged config: " + name, e);
          }
        }
      }
    } catch (Exception e) {
      LOGGER.log(Level.WARNING, "Failed to load default config: " + name, e);
    }

    return config;
  }

  public void createDefaultConfig(String name) {
    String fileName = name.endsWith(".yml") ? name : name + ".yml";
    File file = new File(dataFolder, fileName);
    if (!file.exists()) {
      try (InputStream in = getResource(fileName)) {
        if (in != null) {
          java.nio.file.Files.copy(in, file.toPath());
        }
      } catch (Exception e) {
        LOGGER.log(Level.WARNING, "Failed to create default config: " + name, e);
      }
    }
  }

  public void saveConfig(String name) {
    String fileName = name.endsWith(".yml") ? name : name + ".yml";
    if (mainConfig != null
        && mainConfig.getFile() != null
        && mainConfig.getFile().getName().equals(fileName)) {
      try {
        mainConfig.save();
      } catch (Exception e) {
        LOGGER.log(Level.WARNING, "Failed to save config: " + name, e);
      }
    } else {
      YamlConfiguration config = getConfig(name);
      if (config != null) {
        try {
          config.save();
        } catch (Exception e) {
          LOGGER.log(Level.WARNING, "Failed to save config: " + name, e);
        }
      }
    }
  }

  @SuppressWarnings("unchecked")
  private boolean mergeDefaults(YamlConfiguration config, YamlConfiguration defaults) {
    return mergeMap(config.getDataMap(), defaults.getDataMap());
  }

  @SuppressWarnings("unchecked")
  private boolean mergeMap(
      java.util.Map<String, Object> configMap, java.util.Map<String, Object> defaultMap) {
    boolean changed = false;
    for (java.util.Map.Entry<String, Object> entry : defaultMap.entrySet()) {
      String key = entry.getKey();
      Object defaultVal = entry.getValue();
      Object configVal = configMap.get(key);
      if (configVal == null) {
        configMap.put(key, defaultVal);
        changed = true;
      } else if (defaultVal instanceof java.util.Map && configVal instanceof java.util.Map) {
        if (mergeMap(
            (java.util.Map<String, Object>) configVal,
            (java.util.Map<String, Object>) defaultVal)) {
          changed = true;
        }
      }
    }
    return changed;
  }

  public void reload() {
    createDefaultConfig("config.yml");
    mainConfig = getConfig("config.yml");
    i18n.setLocale(get(ConfigKeys.LANGUAGE));
    i18n.reload();
  }

  public File getDataFolder() {
    return dataFolder;
  }

  public I18n getI18n() {
    return i18n;
  }

  public YamlConfiguration getMainConfig() {
    return mainConfig;
  }

  /** 按类型化配置键读取当前值；缺失时返回键上的默认值。 */
  public <T> T get(ConfigKey<T> key) {
    Objects.requireNonNull(key, "key");
    return key.read(mainConfig);
  }

  /** 按类型化配置键写入并立即落盘。 */
  public <T> void set(ConfigKey<T> key, T value) {
    setRaw(key, value);
    saveConfig("config.yml");
  }

  /** 只写入内存中的配置树，由调用方在批量修改完成后统一保存。 */
  public <T> void setRaw(ConfigKey<T> key, T value) {
    Objects.requireNonNull(key, "key");
    key.write(mainConfig, value);
  }

  public int getIpRegisterCountLimit() {
    return get(ConfigKeys.LOGIN_IP_REGISTER_LIMIT);
  }

  public int getIpCountLimit() {
    return get(ConfigKeys.LOGIN_IP_COUNT_LIMIT);
  }

  public boolean isLimitChineseID() {
    return get(ConfigKeys.LIMIT_CHINESE_ID);
  }

  public boolean isBedrockLoginBypass() {
    return get(ConfigKeys.BEDROCK_LOGIN_BYPASS);
  }

  public boolean isLoginWithSameIP() {
    return get(ConfigKeys.LOGIN_SAME_IP_ENABLED);
  }

  public boolean isEmptyBackpack() {
    return get(ConfigKeys.BEFORE_LOGIN_EMPTY_BACKPACK);
  }

  public int getIPTimeout() {
    return get(ConfigKeys.LOGIN_SAME_IP_TIMEOUT);
  }

  public int getMaxLengthID() {
    return get(ConfigKeys.MAX_NAME_LENGTH);
  }

  public int getMinLengthID() {
    return get(ConfigKeys.MIN_NAME_LENGTH);
  }

  public boolean isBeforeLoginNoDamage() {
    return get(ConfigKeys.BEFORE_LOGIN_NO_DAMAGE);
  }

  public long getReenterInterval() {
    return get(ConfigKeys.LOGIN_REENTER_INTERVAL);
  }

  public boolean isAfterLoginBack() {
    return get(ConfigKeys.LOGIN_AFTER_LOGIN_BACK);
  }

  public boolean isCanTpSpawnLocation() {
    return get(ConfigKeys.BEFORE_LOGIN_CAN_TP_SPAWN);
  }

  public int getAutoKick() {
    return get(ConfigKeys.BEFORE_LOGIN_AUTO_KICK);
  }

  public String getNamePattern() {
    return get(ConfigKeys.NAME_PATTERN);
  }

  public boolean isDeathStateQuitRecordLocation() {
    return get(ConfigKeys.LOGIN_DEATH_STATE_QUIT_RECORD);
  }

  public boolean isFloodgatePrefixProtect() {
    return get(ConfigKeys.BEDROCK_FLOODGATE_PREFIX_PROTECT);
  }

  public boolean isLoopbackLoginBypass() {
    return get(ConfigKeys.LOGIN_LOOPBACK_BYPASS);
  }

  public boolean isBeforeLoginAllowChat() {
    return get(ConfigKeys.BEFORE_LOGIN_ALLOW_CHAT);
  }

  public boolean isBlindingBeforeLogin() {
    return get(ConfigKeys.BEFORE_LOGIN_BLINDING);
  }

  public boolean isTwoFactorEnabled() {
    return get(ConfigKeys.TWO_FACTOR_ENABLED);
  }

  public String getTwoFactorIssuer() {
    return get(ConfigKeys.TWO_FACTOR_ISSUER);
  }

  public int getTwoFactorDigits() {
    return get(ConfigKeys.TWO_FACTOR_DIGITS);
  }

  public int getTwoFactorPeriod() {
    return get(ConfigKeys.TWO_FACTOR_PERIOD);
  }

  public int getTwoFactorRecoveryCodeCount() {
    return get(ConfigKeys.TWO_FACTOR_RECOVERY_CODE_COUNT);
  }

  public int getTwoFactorMaxAttempts() {
    return get(ConfigKeys.TWO_FACTOR_MAX_ATTEMPTS);
  }

  public int getTwoFactorAttemptWindow() {
    return get(ConfigKeys.TWO_FACTOR_ATTEMPT_WINDOW);
  }

  public int getTwoFactorPendingTimeout() {
    return get(ConfigKeys.TWO_FACTOR_PENDING_TIMEOUT);
  }

  public List<Pattern> getCommandWhiteList() {
    return ConfigConstants.compilePatterns(get(ConfigKeys.BEFORE_LOGIN_COMMAND_WHITELIST));
  }

  public boolean isMySQL() {
    return get(ConfigKeys.DATABASE_MYSQL);
  }

  public String getDatabaseHost() {
    return get(ConfigKeys.DATABASE_HOST);
  }

  public int getDatabasePort() {
    return get(ConfigKeys.DATABASE_PORT);
  }

  public String getDatabaseName() {
    return get(ConfigKeys.DATABASE_NAME);
  }

  public String getDatabaseUser() {
    return get(ConfigKeys.DATABASE_USER);
  }

  public String getDatabasePassword() {
    return get(ConfigKeys.DATABASE_PASSWORD);
  }

  public boolean isEnable() {
    return get(ConfigKeys.PROXY_ENABLED);
  }

  public String getProxyHost() {
    return get(ConfigKeys.PROXY_HOST);
  }

  public int getProxyPort() {
    return get(ConfigKeys.PROXY_PORT);
  }

  public String getAuthKey() {
    return get(ConfigKeys.PROXY_AUTH_KEY);
  }

  public String getLoginServerName() {
    return get(ConfigKeys.PROXY_LOGIN_SERVER_NAME);
  }

  public boolean isEmailEnable() {
    return get(ConfigKeys.EMAIL_ENABLED);
  }

  public String getEmailAccount() {
    return get(ConfigKeys.EMAIL_ACCOUNT);
  }

  public String getEmailPassword() {
    return get(ConfigKeys.EMAIL_PASSWORD);
  }

  public String getEmailSmtpHost() {
    return get(ConfigKeys.EMAIL_SMTP_HOST);
  }

  public String getEmailSmtpPort() {
    return get(ConfigKeys.EMAIL_SMTP_PORT);
  }

  public boolean isSSLAuthVerify() {
    return get(ConfigKeys.EMAIL_SSL_AUTH);
  }

  public String getFromPersonal() {
    return get(ConfigKeys.EMAIL_FROM_NAME);
  }
}
