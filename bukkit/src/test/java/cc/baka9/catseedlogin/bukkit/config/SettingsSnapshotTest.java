package cc.baka9.catseedlogin.bukkit.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.common.config.BaseConfigManager;
import cc.baka9.catseedlogin.common.config.ConfigKey;
import cc.baka9.catseedlogin.common.config.ConfigKeys;
import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SettingsSnapshotTest {

  @TempDir Path tempDir;

  @Test
  void snapshotMatchesEverySettingsBackedConfigKeyOnConstruction() {
    TestConfigManager manager = new TestConfigManager(tempDir.toFile());
    SettingsSnapshot snapshot = new SettingsSnapshot(manager, null);

    assertParity(manager, snapshot);
  }

  @Test
  void snapshotMatchesEverySettingsBackedConfigKeyAfterSetAndReload() {
    TestConfigManager manager = new TestConfigManager(tempDir.toFile());
    for (ConfigKey<?> key : snapshotKeys()) {
      setChangedValue(manager, key);
    }
    SettingsSnapshot afterSet = new SettingsSnapshot(manager, null);
    assertParity(manager, afterSet);

    manager.reload();
    SettingsSnapshot afterReload = new SettingsSnapshot(manager, null);
    assertParity(manager, afterReload);
  }

  @Test
  void settingsReadsValuesFromOneImmutableSnapshot() {
    TestConfigManager manager = new TestConfigManager(tempDir.toFile());
    SettingsSnapshot snapshot = new SettingsSnapshot(manager, null);

    Settings settings = new Settings(snapshot);
    assertEquals(snapshot.valueFor(ConfigKeys.LOGIN_IP_COUNT_LIMIT), settings.getIpCountLimit());
    assertEquals(snapshot.valueFor(ConfigKeys.NAME_PATTERN), settings.getNamePattern());
  }

  @Test
  void concurrentReloadNeverExposesMixedSnapshot() throws Exception {
    TestConfigManager manager = new TestConfigManager(tempDir.toFile());
    manager.set(ConfigKeys.LOGIN_IP_COUNT_LIMIT, 0);
    manager.set(ConfigKeys.LOGIN_IP_REGISTER_LIMIT, 0);
    Settings settings = new Settings(new SettingsSnapshot(manager, null));
    Field snapshotField = Settings.class.getDeclaredField("snapshot");
    snapshotField.setAccessible(true);
    AtomicBoolean stop = new AtomicBoolean();
    AtomicReference<String> failure = new AtomicReference<>();
    Thread reader =
        new Thread(
            () -> {
              while (!stop.get()) {
                try {
                  SettingsSnapshot current = (SettingsSnapshot) snapshotField.get(settings);
                  if (current.ipCountLimit != current.ipRegisterCountLimit) {
                    failure.set(
                        "mixed snapshot: "
                            + current.ipCountLimit
                            + " != "
                            + current.ipRegisterCountLimit);
                  }
                } catch (Throwable t) {
                  failure.set(t.toString());
                }
              }
            });
    reader.start();
    for (int i = 1; i <= 200; i++) {
      manager.set(ConfigKeys.LOGIN_IP_COUNT_LIMIT, i);
      manager.set(ConfigKeys.LOGIN_IP_REGISTER_LIMIT, i);
      SettingsSnapshot next = new SettingsSnapshot(manager, null);
      snapshotField.set(settings, next);
    }
    stop.set(true);
    reader.join();
    assertNull(failure.get());
  }

  private static List<ConfigKey<?>> snapshotKeys() {
    List<ConfigKey<?>> keys = new ArrayList<>();
    for (ConfigKey<?> key : ConfigKeys.all()) {
      if (key == ConfigKeys.LANGUAGE) continue;
      if (key == ConfigKeys.SPAWN_LOCATION) continue;
      if (key == ConfigKeys.PROXY_LOGIN_SERVER_NAME) continue;
      keys.add(key);
    }
    return keys;
  }

  private static void assertParity(BaseConfigManager manager, SettingsSnapshot snapshot) {
    List<ConfigKey<?>> keys = snapshotKeys();
    assertEquals(ConfigKeys.all().size() - 3, keys.size());
    for (ConfigKey<?> key : keys) {
      assertEquals(manager.get(key), snapshot.valueFor(key), "snapshot mismatch: " + key.path());
    }
  }

  @SuppressWarnings({"unchecked", "rawtypes"})
  private static void setChangedValue(BaseConfigManager manager, ConfigKey<?> key) {
    Object current = manager.get(key);
    Object changed;
    if (current instanceof Boolean) {
      changed = !((Boolean) current);
    } else if (current instanceof Integer) {
      changed = ((Integer) current) + 1;
    } else if (current instanceof Long) {
      changed = ((Long) current) + 1L;
    } else if (current instanceof String) {
      changed = current + "-changed";
    } else if (current instanceof List) {
      changed = Collections.singletonList("^snapshot-test$");
    } else {
      throw new IllegalArgumentException("unsupported value type for " + key.path());
    }
    manager.set((ConfigKey) key, changed);
  }

  private static final class TestConfigManager extends BaseConfigManager {
    private TestConfigManager(File dataFolder) {
      initConfig(dataFolder, "config.yml");
    }

    @Override
    public InputStream getResource(String name) {
      return SettingsSnapshotTest.class.getResourceAsStream("/" + name);
    }
  }
}