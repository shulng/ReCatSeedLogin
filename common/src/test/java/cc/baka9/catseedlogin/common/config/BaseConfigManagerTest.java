package cc.baka9.catseedlogin.common.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BaseConfigManagerTest {

  @TempDir Path tempDir;

  @Test
  void typedGetReadsValuesFromConfigFile() {
    TestConfigManager manager = new TestConfigManager(tempDir.toFile());

    assertEquals("zh-CN", manager.get(ConfigKeys.LANGUAGE));
    assertEquals(Integer.valueOf(2), manager.get(ConfigKeys.LOGIN_IP_COUNT_LIMIT));
    assertEquals(Boolean.TRUE, manager.get(ConfigKeys.BEFORE_LOGIN_NO_DAMAGE));
  }

  @Test
  void setWritesThroughToDisk() {
    TestConfigManager manager = new TestConfigManager(tempDir.toFile());
    manager.set(ConfigKeys.LOGIN_IP_COUNT_LIMIT, 9);

    TestConfigManager reloaded = new TestConfigManager(tempDir.toFile());
    assertEquals(Integer.valueOf(9), reloaded.get(ConfigKeys.LOGIN_IP_COUNT_LIMIT));
  }

  @Test
  void setRawOnlyUpdatesMemoryUntilSave() {
    TestConfigManager manager = new TestConfigManager(tempDir.toFile());
    manager.setRaw(ConfigKeys.LOGIN_IP_COUNT_LIMIT, 6);

    TestConfigManager reloaded = new TestConfigManager(tempDir.toFile());
    assertEquals(Integer.valueOf(2), reloaded.get(ConfigKeys.LOGIN_IP_COUNT_LIMIT));

    manager.saveConfig("config.yml");
    TestConfigManager afterSave = new TestConfigManager(tempDir.toFile());
    assertEquals(Integer.valueOf(6), afterSave.get(ConfigKeys.LOGIN_IP_COUNT_LIMIT));
  }

  private static final class TestConfigManager extends BaseConfigManager {
    private TestConfigManager(File dataFolder) {
      initConfig(dataFolder, "config.yml");
    }

    @Override
    public InputStream getResource(String name) {
      return BaseConfigManagerTest.class.getResourceAsStream("/" + name);
    }
  }
}
