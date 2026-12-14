package cc.baka9.catseedlogin.common.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ConfigKeysTest {

  @Test
  void allPathsAreUnique() {
    Set<String> paths = new HashSet<>();
    for (ConfigKey<?> key : ConfigKeys.all()) {
      assertTrue(paths.add(key.path()), "重复的配置路径: " + key.path());
    }
    assertEquals(ConfigKeys.all().size(), paths.size());
  }

  @Test
  void allDefaultsArePresent() {
    for (ConfigKey<?> key : ConfigKeys.all()) {
      assertTrue(key.defaultValue() != null, "配置键缺少默认值: " + key.path());
    }
  }

  @Test
  void missingValuesReturnDefaults() {
    YamlConfiguration config = new YamlConfiguration(null);

    assertEquals(Integer.valueOf(2), ConfigKeys.LOGIN_IP_COUNT_LIMIT.read(config));
    assertEquals(Boolean.TRUE, ConfigKeys.BEFORE_LOGIN_NO_DAMAGE.read(config));
    assertEquals(Long.valueOf(60L), ConfigKeys.LOGIN_REENTER_INTERVAL.read(config));
    assertEquals("zh-CN", ConfigKeys.LANGUAGE.read(config));
    assertEquals("127.0.0.1", ConfigKeys.PROXY_HOST.read(config));
    assertEquals(0, ConfigKeys.BEFORE_LOGIN_COMMAND_WHITELIST.read(config).size());
  }

  @Test
  void writtenValuesAreReadBack() {
    YamlConfiguration config = new YamlConfiguration(null);

    ConfigKeys.LOGIN_IP_COUNT_LIMIT.write(config, 7);
    ConfigKeys.BEFORE_LOGIN_NO_DAMAGE.write(config, false);
    ConfigKeys.NAME_PATTERN.write(config, "^[A-Za-z0-9_]+$");
    ConfigKeys.BEFORE_LOGIN_COMMAND_WHITELIST.write(config, Arrays.asList("login", "register"));

    assertEquals(Integer.valueOf(7), ConfigKeys.LOGIN_IP_COUNT_LIMIT.read(config));
    assertFalse(ConfigKeys.BEFORE_LOGIN_NO_DAMAGE.read(config));
    assertEquals("^[A-Za-z0-9_]+$", ConfigKeys.NAME_PATTERN.read(config));
    assertEquals(
        Arrays.asList("login", "register"),
        ConfigKeys.BEFORE_LOGIN_COMMAND_WHITELIST.read(config));
  }

  @Test
  void invalidNumericValueFallsBackToDefault() {
    YamlConfiguration config = new YamlConfiguration(null);
    config.set(ConfigKeys.LOGIN_IP_COUNT_LIMIT.path(), "not-a-number");

    assertEquals(
        ConfigKeys.LOGIN_IP_COUNT_LIMIT.defaultValue(),
        ConfigKeys.LOGIN_IP_COUNT_LIMIT.read(config));
  }

  @Test
  void explicitEmptyListIsNotReplacedByDefault() {
    YamlConfiguration config = new YamlConfiguration(null);
    config.set(ConfigKeys.BEFORE_LOGIN_COMMAND_WHITELIST.path(), Collections.emptyList());

    assertTrue(ConfigKeys.BEFORE_LOGIN_COMMAND_WHITELIST.read(config).isEmpty());
  }
}
