package cc.baka9.catseedlogin.common.proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.common.config.ConfigKeys;
import cc.baka9.catseedlogin.common.config.YamlConfiguration;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ProxyConfigManagerTest {

  @TempDir Path dataDirectory;
  private ProxyConfigManager manager;

  @BeforeEach
  void setUp() {
    manager =
        new ProxyConfigManager(
            dataDirectory.toFile(),
            ProxyConfigManagerTest.class.getClassLoader()::getResourceAsStream);
  }

  @Test
  void reloadPublishesEndpointAndLoginRulesTogether() throws IOException {
    ProxyConfiguration before = manager.snapshot();
    YamlConfiguration file = manager.getConfig("config.yml");
    ConfigKeys.PROXY_HOST.write(file, "127.0.0.2");
    ConfigKeys.PROXY_PORT.write(file, 31000);
    ConfigKeys.PROXY_AUTH_KEY.write(file, "test-key");
    ConfigKeys.PROXY_LOGIN_SERVER_NAME.write(file, "auth-hub");
    ConfigKeys.BEFORE_LOGIN_COMMAND_WHITELIST.write(file, Arrays.asList("[", "/signin .*"));
    file.save();

    assertSame(before, manager.snapshot());
    manager.reload();

    ProxyConfiguration after = manager.snapshot();
    assertEquals("127.0.0.2:31000", after.getProxyAddress());
    assertEquals("test-key", after.getAuthKey());
    assertEquals("auth-hub", after.getLoginServerName());
    assertEquals(1, after.getCommandWhiteList().size());
    assertTrue(after.getCommandWhiteList().get(0).matcher("/signin example").matches());
    assertThrows(UnsupportedOperationException.class, () -> after.getCommandWhiteList().clear());
    assertEquals("127.0.0.1:2333", before.getProxyAddress());
    assertEquals("lobby", before.getLoginServerName());
  }

  @Test
  void typedWritesAreVisibleAndOnlyPersistedValuesSurviveReload() {
    manager.set(ConfigKeys.PROXY_PORT, 31000);
    manager.setRaw(ConfigKeys.PROXY_LOGIN_SERVER_NAME, "temporary");
    assertEquals(31000, manager.snapshot().getPort());
    assertEquals("temporary", manager.snapshot().getLoginServerName());

    manager.reload();

    assertEquals(31000, manager.snapshot().getPort());
    assertEquals("lobby", manager.snapshot().getLoginServerName());
  }
}
