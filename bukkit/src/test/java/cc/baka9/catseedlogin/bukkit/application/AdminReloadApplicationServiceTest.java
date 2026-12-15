package cc.baka9.catseedlogin.bukkit.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.bukkit.testing.TestMessages;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

class AdminReloadApplicationServiceTest {
  @Test
  void reloadRunsStepsInOrderWhenProxyEnabled() {
    FakePort port = new FakePort();
    port.proxyEnabled = true;
    RecordingLogger logger = new RecordingLogger();
    List<String> messages = new ArrayList<>();

    boolean result =
        new AdminReloadApplicationService(port, logger, TestMessages::resolve)
            .reload(messages::add);

    assertTrue(result);
    assertEquals(
        Arrays.asList(
            "reloadConfiguration",
            "reloadDatabase",
            "reloadCache",
            "stopCommunication",
            "startCommunication"),
        port.calls);
    assertEquals(Arrays.asList(TestMessages.resolve(MessageKey.CONFIG_RELOADED_MSG)), messages);
    assertTrue(logger.warnings.isEmpty());
  }

  @Test
  void reloadSkipsCommunicationStartWhenProxyDisabled() {
    FakePort port = new FakePort();
    List<String> messages = new ArrayList<>();

    assertTrue(
        new AdminReloadApplicationService(port, new RecordingLogger(), TestMessages::resolve)
            .reload(messages::add));

    assertEquals(
        Arrays.asList("reloadConfiguration", "reloadDatabase", "reloadCache", "stopCommunication"),
        port.calls);
    assertEquals(Arrays.asList(TestMessages.resolve(MessageKey.CONFIG_RELOADED_MSG)), messages);
  }

  @Test
  void reloadContinuesAfterDatabaseFailure() {
    FakePort port = new FakePort();
    port.proxyEnabled = true;
    port.failDatabase = true;
    RecordingLogger logger = new RecordingLogger();
    List<String> messages = new ArrayList<>();

    assertTrue(
        new AdminReloadApplicationService(port, logger, TestMessages::resolve)
            .reload(messages::add));

    assertEquals(
        Arrays.asList(
            "reloadConfiguration", "reloadDatabase", "stopCommunication", "startCommunication"),
        port.calls);
    assertEquals(Arrays.asList("加载数据库时出错"), logger.warnings);
    assertEquals(Arrays.asList(TestMessages.resolve(MessageKey.CONFIG_RELOADED_MSG)), messages);
  }

  @Test
  void reloadContinuesAfterCacheFailure() {
    FakePort port = new FakePort();
    port.proxyEnabled = true;
    port.failCache = true;
    RecordingLogger logger = new RecordingLogger();
    List<String> messages = new ArrayList<>();

    assertTrue(
        new AdminReloadApplicationService(port, logger, TestMessages::resolve)
            .reload(messages::add));

    assertEquals(
        Arrays.asList(
            "reloadConfiguration",
            "reloadDatabase",
            "reloadCache",
            "stopCommunication",
            "startCommunication"),
        port.calls);
    assertEquals(Arrays.asList("加载数据库时出错"), logger.warnings);
    assertEquals(Arrays.asList(TestMessages.resolve(MessageKey.CONFIG_RELOADED_MSG)), messages);
  }

  @Test
  void reloadContinuesAfterStopFailure() {
    FakePort port = new FakePort();
    port.proxyEnabled = true;
    port.failStop = true;
    RecordingLogger logger = new RecordingLogger();
    List<String> messages = new ArrayList<>();

    assertTrue(
        new AdminReloadApplicationService(port, logger, TestMessages::resolve)
            .reload(messages::add));

    assertEquals(
        Arrays.asList(
            "reloadConfiguration",
            "reloadDatabase",
            "reloadCache",
            "stopCommunication",
            "startCommunication"),
        port.calls);
    assertEquals(Arrays.asList("停止通信服务时出错"), logger.warnings);
    assertEquals(Arrays.asList(TestMessages.resolve(MessageKey.CONFIG_RELOADED_MSG)), messages);
  }

  @Test
  void reloadContinuesAfterStartFailure() {
    FakePort port = new FakePort();
    port.proxyEnabled = true;
    port.failStart = true;
    RecordingLogger logger = new RecordingLogger();
    List<String> messages = new ArrayList<>();

    assertTrue(
        new AdminReloadApplicationService(port, logger, TestMessages::resolve)
            .reload(messages::add));

    assertEquals(Arrays.asList("启动通信服务时出错"), logger.warnings);
    assertEquals(Arrays.asList(TestMessages.resolve(MessageKey.CONFIG_RELOADED_MSG)), messages);
  }

  @Test
  void reloadPropagatesConfigurationFailureBeforeOtherSteps() {
    FakePort port = new FakePort();
    port.failConfiguration = true;
    List<String> messages = new ArrayList<>();

    RuntimeException error =
        assertThrows(
            RuntimeException.class,
            () ->
                new AdminReloadApplicationService(
                        port, new RecordingLogger(), TestMessages::resolve)
                    .reload(messages::add));

    assertEquals("configuration failed", error.getMessage());
    assertEquals(Arrays.asList("reloadConfiguration"), port.calls);
    assertEquals(0, messages.size());
  }

  private static final class RecordingLogger extends Logger {
    private final List<String> warnings = new ArrayList<>();

    RecordingLogger() {
      super("admin-reload-test", null);
      setUseParentHandlers(false);
    }

    @Override
    public void warning(String message) {
      warnings.add(message);
    }
  }

  private static final class FakePort implements AdminReloadApplicationService.Port {
    private final List<String> calls = new ArrayList<>();
    private boolean proxyEnabled;
    private boolean failConfiguration;
    private boolean failDatabase;
    private boolean failCache;
    private boolean failStop;
    private boolean failStart;

    @Override
    public void reloadConfiguration() {
      calls.add("reloadConfiguration");
      if (failConfiguration) {
        throw new RuntimeException("configuration failed");
      }
    }

    @Override
    public void reloadDatabase() throws Exception {
      calls.add("reloadDatabase");
      if (failDatabase) {
        throw new Exception("database failed");
      }
    }

    @Override
    public void reloadCache() throws Exception {
      calls.add("reloadCache");
      if (failCache) {
        throw new Exception("cache failed");
      }
    }

    @Override
    public void stopCommunication() throws Exception {
      calls.add("stopCommunication");
      if (failStop) {
        throw new Exception("stop failed");
      }
    }

    @Override
    public void startCommunication() throws Exception {
      calls.add("startCommunication");
      if (failStart) {
        throw new Exception("start failed");
      }
    }

    @Override
    public boolean isProxyEnabled() {
      return proxyEnabled;
    }
  }
}
