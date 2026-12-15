package cc.baka9.catseedlogin.common.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ConfigMigrationTest {

  @Test
  void migrateMovesLegacyPathsToNewLayout() {
    YamlConfiguration config = new YamlConfiguration(null);
    config.set("settings.ip-register-count-limit", 5);
    config.set("settings.min-length-id", 3);
    config.set("same-ip-login.enabled", true);

    assertTrue(ConfigMigration.migrate(config));

    assertEquals(5, config.getInt(ConfigConstants.Path.SETTINGS_LOGIN_IP_REGISTER_LIMIT, 0));
    assertEquals(3, config.getInt(ConfigConstants.Path.SETTINGS_ACCOUNT_MIN_LENGTH_ID, 0));
    assertTrue(
        config.getBoolean(ConfigConstants.Path.SETTINGS_LOGIN_SAME_IP_ENABLED, false));
    assertFalse(config.contains("settings.ip-register-count-limit"));
    assertFalse(config.contains("settings.min-length-id"));
    assertFalse(config.contains("same-ip-login.enabled"));
  }

  @Test
  void migrateReturnsFalseWhenNoLegacyPathExists() {
    YamlConfiguration config = new YamlConfiguration(null);

    assertFalse(ConfigMigration.migrate(config));
  }

  @Test
  void migrateCopiesLegacyValueOverExistingNewValue() {
    YamlConfiguration config = new YamlConfiguration(null);
    config.set(ConfigConstants.Path.SETTINGS_LOGIN_IP_COUNT_LIMIT, 9);
    config.set("settings.ip-count-limit", 4);

    assertTrue(ConfigMigration.migrate(config));

    // 旧路径存在时按旧值迁移（与升级前行为一致），确保用户升级后不丢配置。
    assertEquals(4, config.getInt(ConfigConstants.Path.SETTINGS_LOGIN_IP_COUNT_LIMIT, 0));
  }
}
