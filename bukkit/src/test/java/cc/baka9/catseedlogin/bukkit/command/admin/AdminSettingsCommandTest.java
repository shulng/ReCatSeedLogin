package cc.baka9.catseedlogin.bukkit.command.admin;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.bukkit.command.admin.AdminSettingsTable.BooleanSetting;
import cc.baka9.catseedlogin.bukkit.command.admin.AdminSettingsTable.NumericKind;
import cc.baka9.catseedlogin.bukkit.command.admin.AdminSettingsTable.NumericSetting;
import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.bukkit.testing.TestMessages;
import cc.baka9.catseedlogin.common.config.ConfigKey;
import cc.baka9.catseedlogin.common.config.ConfigKeys;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;

class AdminSettingsCommandTest {
  private static final String[] BOOLEAN_NAMES = {
    "deathStateQuitRecordLocation", "canTpSpawnLocation", "afterLoginBack",
    "beforeLoginNoDamage", "limitChineseID", "bedrockLoginBypass", "LoginwiththesameIP",
    "loopbackLoginBypass", "beforeLoginAllowChat", "blindingBeforeLogin"
  };
  private static final String[] BOOLEAN_GETTERS = {
    "isDeathStateQuitRecordLocation", "isCanTpSpawnLocation", "isAfterLoginBack",
    "isBeforeLoginNoDamage", "isLimitChineseId", "isBedrockLoginBypass",
    "isLoginWithSameIp", "isLoopbackLoginBypass", "isBeforeLoginAllowChat",
    "isBlindingBeforeLogin"
  };
  private static final String[] BOOLEAN_LABELS = {
    "死亡状态退出游戏记录退出位置", "登录之前强制在登陆地点", "登陆之后返回下线地点",
    "登陆之前不受到伤害", "限制中文游戏名", "基岩版玩家登录跳过", "同IP玩家登录跳过",
    "本地回环地址登录跳过", "登陆之前允许发消息", "登陆之前失明效果"
  };
  private static final ConfigKey<?>[] BOOLEAN_KEYS = {
    ConfigKeys.LOGIN_DEATH_STATE_QUIT_RECORD, ConfigKeys.BEFORE_LOGIN_CAN_TP_SPAWN,
    ConfigKeys.LOGIN_AFTER_LOGIN_BACK, ConfigKeys.BEFORE_LOGIN_NO_DAMAGE,
    ConfigKeys.LIMIT_CHINESE_ID, ConfigKeys.BEDROCK_LOGIN_BYPASS,
    ConfigKeys.LOGIN_SAME_IP_ENABLED, ConfigKeys.LOGIN_LOOPBACK_BYPASS,
    ConfigKeys.BEFORE_LOGIN_ALLOW_CHAT, ConfigKeys.BEFORE_LOGIN_BLINDING
  };

  @Test
  void booleanTableMatchesOriginalMappingAndIsImmutable() {
    assertEquals(10, AdminSettingsTable.BOOLEAN_SETTINGS.size());
    for (int i = 0; i < BOOLEAN_NAMES.length; i++) {
      BooleanSetting setting = AdminSettingsTable.BOOLEAN_SETTINGS.get(i);
      assertEquals(BOOLEAN_NAMES[i], setting.name);
      assertEquals(BOOLEAN_LABELS[i], setting.label);
      assertSame(BOOLEAN_KEYS[i], setting.key);
      assertTrue(setting.getter.test(settings(BOOLEAN_GETTERS[i])));
      assertFalse(setting.getter.test(settings(null)));
    }
    assertThrows(UnsupportedOperationException.class, AdminSettingsTable.BOOLEAN_SETTINGS::clear);
  }

  @Test
  void numericTableMatchesOriginalMappingAndIsImmutable() {
    String[] names = {
      "setAutoKick", "setReenterInterval", "setIdLength", "setIpCountLimit",
      "setIpRegCountLimit"
    };
    int[] minArgs = {2, 2, 3, 2, 2};
    NumericKind[] kinds = {
      NumericKind.INT, NumericKind.LONG, NumericKind.INT, NumericKind.INT, NumericKind.INT
    };
    MessageKey[] messages = {
      MessageKey.ADMIN_AUTO_KICK_SET,
      MessageKey.ADMIN_REENTER_INTERVAL_SET,
      MessageKey.ADMIN_ID_LENGTH_SET,
      MessageKey.ADMIN_IP_LOGIN_LIMIT_SET,
      MessageKey.ADMIN_IP_REG_LIMIT_SET
    };
    ConfigKey<?>[][] keys = {
      {ConfigKeys.BEFORE_LOGIN_AUTO_KICK},
      {ConfigKeys.LOGIN_REENTER_INTERVAL},
      {ConfigKeys.MIN_NAME_LENGTH, ConfigKeys.MAX_NAME_LENGTH},
      {ConfigKeys.LOGIN_IP_COUNT_LIMIT},
      {ConfigKeys.LOGIN_IP_REGISTER_LIMIT}
    };
    assertEquals(5, AdminSettingsTable.NUMERIC_SETTINGS.size());
    for (int i = 0; i < names.length; i++) {
      NumericSetting setting = AdminSettingsTable.NUMERIC_SETTINGS.get(i);
      assertEquals(names[i], setting.name);
      assertEquals(minArgs[i], setting.minArgs);
      assertEquals(kinds[i], setting.kind);
      assertEquals(messages[i], setting.message);
      assertArrayEquals(keys[i], setting.keys.toArray());
      assertThrows(UnsupportedOperationException.class, setting.keys::clear);
    }
    assertSame(
        MessageKey.ADMIN_AUTO_KICK_DISABLED,
        AdminSettingsTable.NUMERIC_SETTINGS.get(0).nonPositiveMessage);
    assertThrows(UnsupportedOperationException.class, AdminSettingsTable.NUMERIC_SETTINGS::clear);
  }

  @Test
  void everyBooleanSettingTogglesCaseInsensitivelyWithOriginalMessage() {
    for (int i = 0; i < BOOLEAN_NAMES.length; i++) {
      boolean before = i % 2 == 0;
      RecordingConfigWriter writer = new RecordingConfigWriter();
      List<String> messages = new ArrayList<>();
      int[] reloads = new int[1];
      AdminSettingsCommand command =
          new AdminSettingsCommand(
              settings(before ? BOOLEAN_GETTERS[i] : null),
              writer,
              () -> reloads[0]++,
              TestMessages::resolve);
      String commandName = BOOLEAN_NAMES[i].toUpperCase(Locale.ROOT);
      assertTrue(command.execute(recordingSender(messages), new String[] {commandName}));
      assertEquals(1, writer.keys.size());
      assertSame(BOOLEAN_KEYS[i], writer.keys.get(0));
      assertEquals(!before, writer.values.get(0));
      assertEquals(1, reloads[0]);
      MessageKey expectedMessageKey =
          before ? MessageKey.ADMIN_TOGGLE_OFF : MessageKey.ADMIN_TOGGLE_ON;
      assertEquals(
          Arrays.asList(TestMessages.resolve(expectedMessageKey, BOOLEAN_LABELS[i])), messages);
    }
  }

  @Test
  void numericCommandsParseSetReloadAndFormatSuccessMessages() {
    assertNumericSuccess(
        new String[] {"setAutoKick", "5"},
        new ConfigKey<?>[] {ConfigKeys.BEFORE_LOGIN_AUTO_KICK},
        new Object[] {5},
        TestMessages.resolve(MessageKey.ADMIN_AUTO_KICK_SET, 5));
    assertNumericSuccess(
        new String[] {"setAutoKick", "0"},
        new ConfigKey<?>[] {ConfigKeys.BEFORE_LOGIN_AUTO_KICK},
        new Object[] {0},
        TestMessages.resolve(MessageKey.ADMIN_AUTO_KICK_DISABLED, 0));
    assertNumericSuccess(
        new String[] {"setAutoKick", "-3"},
        new ConfigKey<?>[] {ConfigKeys.BEFORE_LOGIN_AUTO_KICK},
        new Object[] {-3},
        TestMessages.resolve(MessageKey.ADMIN_AUTO_KICK_DISABLED, -3));
    assertNumericSuccess(
        new String[] {"setReenterInterval", "9223372036854775807"},
        new ConfigKey<?>[] {ConfigKeys.LOGIN_REENTER_INTERVAL},
        new Object[] {Long.MAX_VALUE},
        TestMessages.resolve(MessageKey.ADMIN_REENTER_INTERVAL_SET, Long.MAX_VALUE));
    assertNumericSuccess(
        new String[] {"setIdLength", "3", "12"},
        new ConfigKey<?>[] {ConfigKeys.MIN_NAME_LENGTH, ConfigKeys.MAX_NAME_LENGTH},
        new Object[] {3, 12},
        TestMessages.resolve(MessageKey.ADMIN_ID_LENGTH_SET, 3, 12));
    assertNumericSuccess(
        new String[] {"setIpCountLimit", "0"},
        new ConfigKey<?>[] {ConfigKeys.LOGIN_IP_COUNT_LIMIT},
        new Object[] {0},
        TestMessages.resolve(MessageKey.ADMIN_IP_LOGIN_LIMIT_SET, 0));
    assertNumericSuccess(
        new String[] {"setIpRegCountLimit", "-1"},
        new ConfigKey<?>[] {ConfigKeys.LOGIN_IP_REGISTER_LIMIT},
        new Object[] {-1},
        TestMessages.resolve(MessageKey.ADMIN_IP_REG_LIMIT_SET, -1));
    assertNumericSuccess(
        new String[] {"setAutoKick", "7", "ignored"},
        new ConfigKey<?>[] {ConfigKeys.BEFORE_LOGIN_AUTO_KICK},
        new Object[] {7},
        TestMessages.resolve(MessageKey.ADMIN_AUTO_KICK_SET, 7));
  }

  @Test
  void everyNumericCommandNameIsCaseInsensitive() {
    for (NumericSetting setting : AdminSettingsTable.NUMERIC_SETTINGS) {
      String[] args = new String[setting.minArgs];
      args[0] = setting.name.toUpperCase(Locale.ROOT);
      for (int i = 1; i < args.length; i++) args[i] = "1";
      RecordingConfigWriter writer = new RecordingConfigWriter();
      List<String> messages = new ArrayList<>();
      int[] reloads = new int[1];
      AdminSettingsCommand command =
          new AdminSettingsCommand(
              settings(null), writer, () -> reloads[0]++, TestMessages::resolve);
      assertTrue(command.execute(recordingSender(messages), args), setting.name);
      assertEquals(1, reloads[0], setting.name);
      assertEquals(setting.keys.size(), writer.keys.size(), setting.name);
      assertEquals(1, messages.size(), setting.name);
    }
  }

  @Test
  void invalidNumericArgumentsSendNumberMessageWithoutWritingOrReloading() {
    assertNumberFormatRejected(new String[] {"setAutoKick", "not-a-number"});
    assertNumberFormatRejected(new String[] {"setAutoKick", "2147483648"});
    assertNumberFormatRejected(new String[] {"setReenterInterval", "2147483648x"});
    assertNumberFormatRejected(new String[] {"setIdLength", "1", "oops"});
    assertNumberFormatRejected(new String[] {"setIpCountLimit", "99999999999"});
    assertNumberFormatRejected(new String[] {"setIpRegCountLimit", "1.5"});
    assertFalse(
        new AdminSettingsCommand(
                settings(null), new RecordingConfigWriter(), () -> {}, TestMessages::resolve)
            .execute(recordingSender(new ArrayList<>()), new String[] {"setAutoKick"}));
    assertFalse(
        new AdminSettingsCommand(
                settings(null), new RecordingConfigWriter(), () -> {}, TestMessages::resolve)
            .execute(recordingSender(new ArrayList<>()), new String[] {"setIdLength", "1"}));
  }

  @Test
  void unknownOrEmptyCommandDoesNothing() {
    RecordingConfigWriter writer = new RecordingConfigWriter();
    List<String> messages = new ArrayList<>();
    int[] reloads = new int[1];
    AdminSettingsCommand command =
        new AdminSettingsCommand(
            settings(null), writer, () -> reloads[0]++, TestMessages::resolve);
    CommandSender sender = recordingSender(messages);
    assertFalse(command.execute(sender, new String[0]));
    assertFalse(command.execute(sender, new String[] {"notACommand"}));
    assertFalse(command.execute(sender, new String[] {"setAutoKic"}));
    assertTrue(writer.keys.isEmpty());
    assertTrue(messages.isEmpty());
    assertEquals(0, reloads[0]);
  }

  @Test
  void toggleCatchesExceptionsFromReadingOrWriting() {
    List<String> messages = new ArrayList<>();
    RecordingConfigWriter writer = new RecordingConfigWriter();
    writer.failure = new IllegalStateException("boom");
    int[] reloads = new int[1];
    AdminSettingsCommand command =
        new AdminSettingsCommand(
            settings(null), writer, () -> reloads[0]++, TestMessages::resolve);
    assertTrue(command.execute(recordingSender(messages), new String[] {"limitChineseID"}));
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.ADMIN_SET_FAILED, "boom")), messages);
    assertEquals(0, reloads[0]);
  }

  @Test
  void numericSettingDoesNotCatchNonNumberFormatException() {
    RecordingConfigWriter writer = new RecordingConfigWriter();
    writer.failure = new IllegalStateException("boom");
    AdminSettingsCommand command =
        new AdminSettingsCommand(
            settings(null), writer, () -> {}, TestMessages::resolve);
    List<String> messages = new ArrayList<>();
    assertThrows(
        IllegalStateException.class,
        () -> command.execute(recordingSender(messages), new String[] {"setIpCountLimit", "1"}));
  }

  @Test
  void setSpawnLocationRequiresPlayerAndSetsLocation() {
    RecordingConfigWriter consoleWriter = new RecordingConfigWriter();
    List<String> consoleMessages = new ArrayList<>();
    int[] consoleReloads = new int[1];
    AdminSettingsCommand consoleCommand =
        new AdminSettingsCommand(
            settings(null), consoleWriter, () -> consoleReloads[0]++, TestMessages::resolve);
    assertTrue(
        consoleCommand.execute(
            recordingSender(consoleMessages), new String[] {"setSpawnLocation"}));
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.CANNOT_USE_FROM_CONSOLE)), consoleMessages);
    assertTrue(consoleWriter.keys.isEmpty());
    assertTrue(consoleWriter.locations.isEmpty());
    assertEquals(0, consoleReloads[0]);

    Location location = new Location(null, 1.5, 2.5, 3.5);
    RecordingConfigWriter playerWriter = new RecordingConfigWriter();
    List<String> playerMessages = new ArrayList<>();
    int[] playerReloads = new int[1];
    AdminSettingsCommand playerCommand =
        new AdminSettingsCommand(
            settings(null), playerWriter, () -> playerReloads[0]++, TestMessages::resolve);
    assertTrue(
        playerCommand.execute(
            playerAt(location, playerMessages), new String[] {"SETSPAWNLOCATION", "extra"}));
    assertSame(location, playerWriter.locations.get(0));
    assertEquals(1, playerWriter.locations.size());
    assertTrue(playerWriter.keys.isEmpty());
    assertEquals(1, playerReloads[0]);
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.SPAWN_LOCATION_SET_MSG)), playerMessages);
  }

  private static void assertNumericSuccess(
      String[] args, ConfigKey<?>[] expectedKeys, Object[] expectedValues, String expectedMessage) {
    RecordingConfigWriter writer = new RecordingConfigWriter();
    List<String> messages = new ArrayList<>();
    int[] reloads = new int[1];
    AdminSettingsCommand command =
        new AdminSettingsCommand(
            settings(null), writer, () -> reloads[0]++, TestMessages::resolve);
    assertTrue(command.execute(recordingSender(messages), args));
    assertArrayEquals(expectedKeys, writer.keys.toArray());
    assertArrayEquals(expectedValues, writer.values.toArray());
    assertEquals(1, reloads[0]);
    assertEquals(Arrays.asList(expectedMessage), messages);
  }

  private static void assertNumberFormatRejected(String[] args) {
    RecordingConfigWriter writer = new RecordingConfigWriter();
    List<String> messages = new ArrayList<>();
    int[] reloads = new int[1];
    AdminSettingsCommand command =
        new AdminSettingsCommand(
            settings(null), writer, () -> reloads[0]++, TestMessages::resolve);
    assertTrue(command.execute(recordingSender(messages), args));
    assertEquals(Arrays.asList(TestMessages.resolve(MessageKey.ADMIN_ENTER_NUMBER)), messages);
    assertTrue(writer.keys.isEmpty());
    assertEquals(0, reloads[0]);
  }

  private static LoginPolicySettings settings(String trueGetter) {
    return (LoginPolicySettings)
        Proxy.newProxyInstance(
            LoginPolicySettings.class.getClassLoader(),
            new Class<?>[] {LoginPolicySettings.class},
            (proxy, method, args) -> {
              if (method.getName().equals("equals")) return proxy == args[0];
              if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
              if (method.getName().equals("toString")) return "settings";
              if (method.getReturnType() == boolean.class) {
                return trueGetter != null && method.getName().equals(trueGetter);
              }
              if (method.getReturnType() == int.class) return 0;
              if (method.getReturnType() == long.class) return 0L;
              return null;
            });
  }

  private static CommandSender recordingSender(List<String> messages) {
    return (CommandSender)
        Proxy.newProxyInstance(
            CommandSender.class.getClassLoader(),
            new Class<?>[] {CommandSender.class},
            (proxy, method, args) -> {
              if (method.getName().equals("sendMessage") && args != null && args.length == 1) {
                messages.add(String.valueOf(args[0]));
                return null;
              }
              if (method.getName().equals("equals")) return proxy == args[0];
              if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
              if (method.getName().equals("toString")) return "sender";
              return null;
            });
  }

  private static Player playerAt(Location location, List<String> messages) {
    return (Player)
        Proxy.newProxyInstance(
            Player.class.getClassLoader(),
            new Class<?>[] {Player.class},
            (proxy, method, args) -> {
              if (method.getName().equals("getLocation")) return location;
              if (method.getName().equals("sendMessage") && args != null && args.length == 1) {
                messages.add(String.valueOf(args[0]));
                return null;
              }
              if (method.getName().equals("equals")) return proxy == args[0];
              if (method.getName().equals("hashCode")) return System.identityHashCode(proxy);
              if (method.getName().equals("toString")) return "player";
              return null;
            });
  }

  private static final class RecordingConfigWriter implements AdminSettingsCommand.ConfigWriter {
    final List<ConfigKey<?>> keys = new ArrayList<>();
    final List<Object> values = new ArrayList<>();
    final List<Location> locations = new ArrayList<>();
    RuntimeException failure;

    @Override
    public <T> void set(ConfigKey<T> key, T value) {
      if (failure != null) throw failure;
      keys.add(key);
      values.add(value);
    }

    @Override
    public void setSpawnLocation(Location location) {
      if (failure != null) throw failure;
      locations.add(location);
    }
  }
}
