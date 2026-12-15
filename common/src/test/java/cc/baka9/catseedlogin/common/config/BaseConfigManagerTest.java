package cc.baka9.catseedlogin.common.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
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

  @Test
  void localizedMessagesStayWithTheirConfigurationAcrossReloads() {
    TestConfigManager first = new TestConfigManager(tempDir.resolve("first").toFile());
    TestConfigManager second = new TestConfigManager(tempDir.resolve("second").toFile());
    MessageResolver firstMessages = first.getI18n();
    MessageResolver secondMessages = second.getI18n();

    second.set(ConfigKeys.LANGUAGE, "en-US");
    second.reload();

    MessageKey key = MessageKey.ADMIN_STATUS_LOGIN_SERVER;
    assertEquals("\u00a7e登录服务器: \u00a7fhub", firstMessages.resolve(key, "hub"));
    assertEquals("\u00a7eLogin server: \u00a7fhub", secondMessages.resolve(key, "hub"));

    first.set(ConfigKeys.LANGUAGE, "en-US");
    first.reload();
    second.set(ConfigKeys.LANGUAGE, "zh-CN");
    second.reload();

    assertEquals("\u00a7eLogin server: \u00a7fhub", firstMessages.resolve(key, "hub"));
    assertEquals("\u00a7e登录服务器: \u00a7fhub", secondMessages.resolve(key, "hub"));
  }

  @Test
  void reloadRereadsLocalLanguageOverridesWithoutReplacingTheResolver() throws IOException {
    TestConfigManager manager = new TestConfigManager(tempDir.toFile());
    MessageResolver messages = manager.getI18n();
    Path languages = Files.createDirectories(tempDir.resolve("languages"));
    Files.write(
        languages.resolve("zh-CN.yml"),
        Collections.singletonList("ADMIN_STATUS_LOGIN_SERVER: \"&6自定义 {0}\""),
        StandardCharsets.UTF_8);

    manager.reload();

    assertEquals(
        "\u00a76自定义 hub", messages.resolve(MessageKey.ADMIN_STATUS_LOGIN_SERVER, "hub"));
    assertEquals("\u00a7a配置文件已重新加载!", messages.resolve(MessageKey.CONFIG_RELOADED));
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
