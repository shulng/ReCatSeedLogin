package cc.baka9.catseedlogin.bukkit.command.admin;

import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.common.config.ConfigKey;
import cc.baka9.catseedlogin.common.config.ConfigKeys;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

/** 配置项管理子命令的共享描述表：命令名、配置键、读取方式与文案集中声明。 */
final class AdminSettingsTable {
  private AdminSettingsTable() {}

  static final List<BooleanSetting> BOOLEAN_SETTINGS = Collections.unmodifiableList(Arrays.asList(
          booleanSetting("deathStateQuitRecordLocation", ConfigKeys.LOGIN_DEATH_STATE_QUIT_RECORD,
              LoginPolicySettings::isDeathStateQuitRecordLocation, "死亡状态退出游戏记录退出位置"),
          booleanSetting("canTpSpawnLocation", ConfigKeys.BEFORE_LOGIN_CAN_TP_SPAWN,
              LoginPolicySettings::isCanTpSpawnLocation, "登录之前强制在登陆地点"),
          booleanSetting("afterLoginBack", ConfigKeys.LOGIN_AFTER_LOGIN_BACK,
              LoginPolicySettings::isAfterLoginBack, "登陆之后返回下线地点"),
          booleanSetting("beforeLoginNoDamage", ConfigKeys.BEFORE_LOGIN_NO_DAMAGE,
              LoginPolicySettings::isBeforeLoginNoDamage, "登陆之前不受到伤害"),
          booleanSetting("limitChineseID", ConfigKeys.LIMIT_CHINESE_ID,
              LoginPolicySettings::isLimitChineseId, "限制中文游戏名"),
          booleanSetting("bedrockLoginBypass", ConfigKeys.BEDROCK_LOGIN_BYPASS,
              LoginPolicySettings::isBedrockLoginBypass, "基岩版玩家登录跳过"),
          booleanSetting("LoginwiththesameIP", ConfigKeys.LOGIN_SAME_IP_ENABLED,
              LoginPolicySettings::isLoginWithSameIp, "同IP玩家登录跳过"),
          booleanSetting("loopbackLoginBypass", ConfigKeys.LOGIN_LOOPBACK_BYPASS,
              LoginPolicySettings::isLoopbackLoginBypass, "本地回环地址登录跳过"),
          booleanSetting("beforeLoginAllowChat", ConfigKeys.BEFORE_LOGIN_ALLOW_CHAT,
              LoginPolicySettings::isBeforeLoginAllowChat, "登陆之前允许发消息"),
          booleanSetting("blindingBeforeLogin", ConfigKeys.BEFORE_LOGIN_BLINDING,
              LoginPolicySettings::isBlindingBeforeLogin, "登陆之前失明效果")));

  static final List<NumericSetting> NUMERIC_SETTINGS = Collections.unmodifiableList(Arrays.asList(
          autoKickSetting(),
          numericSetting("setReenterInterval", 2, NumericKind.LONG,
              MessageKey.ADMIN_REENTER_INTERVAL_SET, ConfigKeys.LOGIN_REENTER_INTERVAL),
          numericSetting("setIdLength", 3, NumericKind.INT,
              MessageKey.ADMIN_ID_LENGTH_SET, ConfigKeys.MIN_NAME_LENGTH,
              ConfigKeys.MAX_NAME_LENGTH),
          numericSetting("setIpCountLimit", 2, NumericKind.INT,
              MessageKey.ADMIN_IP_LOGIN_LIMIT_SET, ConfigKeys.LOGIN_IP_COUNT_LIMIT),
          numericSetting("setIpRegCountLimit", 2, NumericKind.INT,
              MessageKey.ADMIN_IP_REG_LIMIT_SET, ConfigKeys.LOGIN_IP_REGISTER_LIMIT)));

  private static BooleanSetting booleanSetting(
      String name, ConfigKey<Boolean> key, Predicate<LoginPolicySettings> getter, String label) {
    return new BooleanSetting(name, key, getter, label);
  }

  private static NumericSetting numericSetting(
      String name, int minArgs, NumericKind kind, MessageKey message, ConfigKey<?>... keys) {
    return new NumericSetting(name, minArgs, kind, message, null, keys);
  }

  private static NumericSetting autoKickSetting() {
    return new NumericSetting(
        "setAutoKick",
        2,
        NumericKind.INT,
        MessageKey.ADMIN_AUTO_KICK_SET,
        MessageKey.ADMIN_AUTO_KICK_DISABLED,
        ConfigKeys.BEFORE_LOGIN_AUTO_KICK);
  }

  static final class BooleanSetting {
    final String name;
    final ConfigKey<Boolean> key;
    final Predicate<LoginPolicySettings> getter;
    final String label;

    BooleanSetting(
        String name, ConfigKey<Boolean> key, Predicate<LoginPolicySettings> getter, String label) {
      this.name = name;
      this.key = key;
      this.getter = getter;
      this.label = label;
    }
  }

  static final class NumericSetting {
    final String name;
    final int minArgs;
    final NumericKind kind;
    final MessageKey message;
    final MessageKey nonPositiveMessage;
    final List<ConfigKey<?>> keys;

    NumericSetting(
        String name,
        int minArgs,
        NumericKind kind,
        MessageKey message,
        MessageKey nonPositiveMessage,
        ConfigKey<?>... keys) {
      this.name = name;
      this.minArgs = minArgs;
      this.kind = kind;
      this.message = message;
      this.nonPositiveMessage = nonPositiveMessage;
      this.keys = Collections.unmodifiableList(Arrays.asList(keys));
    }

    MessageKey messageFor(Object[] values) {
      if (nonPositiveMessage != null && ((Number) values[0]).longValue() <= 0) {
        return nonPositiveMessage;
      }
      return message;
    }
  }

  enum NumericKind {
    INT {
      @Override
      Object parse(String text) {
        return Integer.parseInt(text);
      }
    },
    LONG {
      @Override
      Object parse(String text) {
        return Long.parseLong(text);
      }
    };

    abstract Object parse(String text);
  }
}
