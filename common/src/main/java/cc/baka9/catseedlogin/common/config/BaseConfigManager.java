package cc.baka9.catseedlogin.common.config;

import cc.baka9.catseedlogin.common.i18n.I18n;
import java.io.File;
import java.io.InputStream;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 配置文件管理基类。
 *
 * <p>配置项以 {@link ConfigKeys} 中的 {@link ConfigKey} 为唯一事实来源：读取通过 {@link #get(ConfigKey)}， 写入通过 {@link
 * #set(ConfigKey, Object)} / {@link #setRaw(ConfigKey, Object)}。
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
    return mergeMap(config.internalData(), defaults.internalData());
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
}