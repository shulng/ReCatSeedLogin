package cc.baka9.catseedlogin.common.config;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * 全部配置项的唯一事实来源。
 *
 * <p>路径引用 {@link ConfigConstants.Path}，默认值引用 {@link ConfigConstants}；任何新增配置项都必须在这里登记， 读取方通过 {@link
 * BaseConfigManager#get(ConfigKey)} 获取，保存方通过对应方法写回。
 */
public final class ConfigKeys {

  public static final ConfigKey<String> LANGUAGE =
      ConfigKey.string(ConfigConstants.Path.LANGUAGE, ConfigConstants.DEFAULT_LANGUAGE);

  // ---- settings.account 账号规则 ----
  public static final ConfigKey<Boolean> LIMIT_CHINESE_ID =
      ConfigKey.bool(ConfigConstants.Path.SETTINGS_ACCOUNT_LIMIT_CHINESE_ID, true);
  public static final ConfigKey<Integer> MIN_NAME_LENGTH =
      ConfigKey.integer(
          ConfigConstants.Path.SETTINGS_ACCOUNT_MIN_LENGTH_ID,
          ConfigConstants.DEFAULT_MIN_NAME_LENGTH);
  public static final ConfigKey<Integer> MAX_NAME_LENGTH =
      ConfigKey.integer(
          ConfigConstants.Path.SETTINGS_ACCOUNT_MAX_LENGTH_ID,
          ConfigConstants.DEFAULT_MAX_NAME_LENGTH);
  public static final ConfigKey<String> NAME_PATTERN =
      ConfigKey.string(
          ConfigConstants.Path.SETTINGS_ACCOUNT_NAME_PATTERN, ConfigConstants.DEFAULT_NAME_PATTERN);

  // ---- settings.before-login 登录前限制 ----
  public static final ConfigKey<Boolean> BEFORE_LOGIN_NO_DAMAGE =
      ConfigKey.bool(ConfigConstants.Path.SETTINGS_BEFORE_LOGIN_NO_DAMAGE, true);
  public static final ConfigKey<Boolean> BEFORE_LOGIN_CAN_TP_SPAWN =
      ConfigKey.bool(ConfigConstants.Path.SETTINGS_BEFORE_LOGIN_CAN_TP_SPAWN, true);
  public static final ConfigKey<Boolean> BEFORE_LOGIN_ALLOW_CHAT =
      ConfigKey.bool(ConfigConstants.Path.SETTINGS_BEFORE_LOGIN_ALLOW_CHAT, false);
  public static final ConfigKey<Boolean> BEFORE_LOGIN_BLINDING =
      ConfigKey.bool(ConfigConstants.Path.SETTINGS_BEFORE_LOGIN_BLINDING, false);
  public static final ConfigKey<Boolean> BEFORE_LOGIN_EMPTY_BACKPACK =
      ConfigKey.bool(ConfigConstants.Path.SETTINGS_BEFORE_LOGIN_EMPTY_BACKPACK, true);
  public static final ConfigKey<Integer> BEFORE_LOGIN_AUTO_KICK =
      ConfigKey.integer(
          ConfigConstants.Path.SETTINGS_BEFORE_LOGIN_AUTO_KICK,
          ConfigConstants.DEFAULT_AUTO_KICK_SECONDS);
  public static final ConfigKey<List<String>> BEFORE_LOGIN_COMMAND_WHITELIST =
      ConfigKey.stringList(
          ConfigConstants.Path.SETTINGS_BEFORE_LOGIN_COMMAND_WHITELIST, Collections.emptyList());

  // ---- settings.login 登录流程 ----
  public static final ConfigKey<Boolean> LOGIN_LOOPBACK_BYPASS =
      ConfigKey.bool(ConfigConstants.Path.SETTINGS_LOGIN_LOOPBACK_BYPASS, false);
  public static final ConfigKey<Long> LOGIN_REENTER_INTERVAL =
      ConfigKey.longValue(
          ConfigConstants.Path.SETTINGS_LOGIN_REENTER_INTERVAL,
          ConfigConstants.DEFAULT_REENTER_INTERVAL_TICKS);
  public static final ConfigKey<Boolean> LOGIN_AFTER_LOGIN_BACK =
      ConfigKey.bool(ConfigConstants.Path.SETTINGS_LOGIN_AFTER_LOGIN_BACK, true);
  public static final ConfigKey<Boolean> LOGIN_DEATH_STATE_QUIT_RECORD =
      ConfigKey.bool(ConfigConstants.Path.SETTINGS_LOGIN_DEATH_STATE_QUIT_RECORD, true);
  public static final ConfigKey<Integer> LOGIN_IP_REGISTER_LIMIT =
      ConfigKey.integer(
          ConfigConstants.Path.SETTINGS_LOGIN_IP_REGISTER_LIMIT,
          ConfigConstants.DEFAULT_IP_REGISTER_LIMIT);
  public static final ConfigKey<Integer> LOGIN_IP_COUNT_LIMIT =
      ConfigKey.integer(
          ConfigConstants.Path.SETTINGS_LOGIN_IP_COUNT_LIMIT,
          ConfigConstants.DEFAULT_IP_LOGIN_LIMIT);
  public static final ConfigKey<Boolean> LOGIN_SAME_IP_ENABLED =
      ConfigKey.bool(ConfigConstants.Path.SETTINGS_LOGIN_SAME_IP_ENABLED, false);
  public static final ConfigKey<Integer> LOGIN_SAME_IP_TIMEOUT =
      ConfigKey.integer(
          ConfigConstants.Path.SETTINGS_LOGIN_SAME_IP_TIMEOUT,
          ConfigConstants.DEFAULT_IP_TIMEOUT_MINUTES);

  // ---- two-factor 两步验证 ----
  public static final ConfigKey<Boolean> TWO_FACTOR_ENABLED =
      ConfigKey.bool(
          ConfigConstants.Path.TWO_FACTOR_ENABLED, ConfigConstants.DEFAULT_TWO_FACTOR_ENABLED);
  public static final ConfigKey<String> TWO_FACTOR_ISSUER =
      ConfigKey.string(
          ConfigConstants.Path.TWO_FACTOR_ISSUER, ConfigConstants.DEFAULT_TWO_FACTOR_ISSUER);
  public static final ConfigKey<Integer> TWO_FACTOR_DIGITS =
      ConfigKey.integer(
          ConfigConstants.Path.TWO_FACTOR_DIGITS, ConfigConstants.DEFAULT_TWO_FACTOR_DIGITS);
  public static final ConfigKey<Integer> TWO_FACTOR_PERIOD =
      ConfigKey.integer(
          ConfigConstants.Path.TWO_FACTOR_PERIOD, ConfigConstants.DEFAULT_TWO_FACTOR_PERIOD);
  public static final ConfigKey<Integer> TWO_FACTOR_RECOVERY_CODE_COUNT =
      ConfigKey.integer(
          ConfigConstants.Path.TWO_FACTOR_RECOVERY_CODE_COUNT,
          ConfigConstants.DEFAULT_TWO_FACTOR_RECOVERY_CODE_COUNT);
  public static final ConfigKey<Integer> TWO_FACTOR_MAX_ATTEMPTS =
      ConfigKey.integer(
          ConfigConstants.Path.TWO_FACTOR_MAX_ATTEMPTS,
          ConfigConstants.DEFAULT_TWO_FACTOR_MAX_ATTEMPTS);
  public static final ConfigKey<Integer> TWO_FACTOR_ATTEMPT_WINDOW =
      ConfigKey.integer(
          ConfigConstants.Path.TWO_FACTOR_ATTEMPT_WINDOW,
          ConfigConstants.DEFAULT_TWO_FACTOR_ATTEMPT_WINDOW);
  public static final ConfigKey<Integer> TWO_FACTOR_PENDING_TIMEOUT =
      ConfigKey.integer(
          ConfigConstants.Path.TWO_FACTOR_PENDING_TIMEOUT,
          ConfigConstants.DEFAULT_TWO_FACTOR_PENDING_TIMEOUT);

  // ---- bedrock 基岩版 ----
  public static final ConfigKey<Boolean> BEDROCK_LOGIN_BYPASS =
      ConfigKey.bool(ConfigConstants.Path.BEDROCK_LOGIN_BYPASS, true);
  public static final ConfigKey<Boolean> BEDROCK_FLOODGATE_PREFIX_PROTECT =
      ConfigKey.bool(ConfigConstants.Path.BEDROCK_FLOODGATE_PREFIX, true);

  // ---- spawn 登录点 ----
  public static final ConfigKey<String> SPAWN_LOCATION =
      ConfigKey.string(ConfigConstants.Path.SPAWN_LOCATION, "");

  // ---- database 连接信息 ----
  public static final ConfigKey<Boolean> DATABASE_MYSQL =
      ConfigKey.bool(ConfigConstants.Path.DATABASE_MYSQL, false);
  public static final ConfigKey<String> DATABASE_HOST =
      ConfigKey.string(ConfigConstants.Path.DATABASE_HOST, ConfigConstants.DEFAULT_MYSQL_HOST);
  public static final ConfigKey<Integer> DATABASE_PORT =
      ConfigKey.integer(ConfigConstants.Path.DATABASE_PORT, ConfigConstants.DEFAULT_MYSQL_PORT);
  public static final ConfigKey<String> DATABASE_NAME =
      ConfigKey.string(ConfigConstants.Path.DATABASE_NAME, ConfigConstants.DEFAULT_DATABASE_NAME);
  public static final ConfigKey<String> DATABASE_USER =
      ConfigKey.string(ConfigConstants.Path.DATABASE_USER, ConfigConstants.DEFAULT_DATABASE_USER);
  public static final ConfigKey<String> DATABASE_PASSWORD =
      ConfigKey.string(
          ConfigConstants.Path.DATABASE_PASSWORD, ConfigConstants.DEFAULT_DATABASE_PASSWORD);

  // ---- email 邮件 ----
  public static final ConfigKey<Boolean> EMAIL_ENABLED =
      ConfigKey.bool(ConfigConstants.Path.EMAIL_ENABLED, false);
  public static final ConfigKey<String> EMAIL_ACCOUNT =
      ConfigKey.string(ConfigConstants.Path.EMAIL_ACCOUNT, ConfigConstants.DEFAULT_EMAIL_ACCOUNT);
  public static final ConfigKey<String> EMAIL_PASSWORD =
      ConfigKey.string(ConfigConstants.Path.EMAIL_PASSWORD, ConfigConstants.DEFAULT_EMAIL_PASSWORD);
  public static final ConfigKey<String> EMAIL_SMTP_HOST =
      ConfigKey.string(ConfigConstants.Path.EMAIL_SMTP_HOST, ConfigConstants.DEFAULT_SMTP_HOST);
  public static final ConfigKey<String> EMAIL_SMTP_PORT =
      ConfigKey.string(ConfigConstants.Path.EMAIL_SMTP_PORT, ConfigConstants.DEFAULT_SMTP_PORT);
  public static final ConfigKey<Boolean> EMAIL_SSL_AUTH =
      ConfigKey.bool(ConfigConstants.Path.EMAIL_SSL_AUTH, true);
  public static final ConfigKey<String> EMAIL_FROM_NAME =
      ConfigKey.string(ConfigConstants.Path.EMAIL_FROM_NAME, ConfigConstants.DEFAULT_FROM_NAME);

  // ---- proxy 代理通信 ----
  public static final ConfigKey<Boolean> PROXY_ENABLED =
      ConfigKey.bool(ConfigConstants.Path.PROXY_ENABLED, false);
  public static final ConfigKey<String> PROXY_HOST =
      ConfigKey.string(ConfigConstants.Path.PROXY_HOST, ConfigConstants.DEFAULT_PROXY_HOST);
  public static final ConfigKey<Integer> PROXY_PORT =
      ConfigKey.integer(ConfigConstants.Path.PROXY_PORT, ConfigConstants.DEFAULT_PROXY_PORT);
  public static final ConfigKey<String> PROXY_AUTH_KEY =
      ConfigKey.string(ConfigConstants.Path.PROXY_AUTH_KEY, ConfigConstants.DEFAULT_PROXY_AUTH_KEY);
  public static final ConfigKey<String> PROXY_LOGIN_SERVER_NAME =
      ConfigKey.string(
          ConfigConstants.Path.PROXY_LOGIN_SERVER_NAME,
          ConfigConstants.DEFAULT_PROXY_LOGIN_SERVER_NAME);

  private static final List<ConfigKey<?>> ALL =
      Collections.unmodifiableList(
          Arrays.<ConfigKey<?>>asList(
              LANGUAGE,
              LIMIT_CHINESE_ID,
              MIN_NAME_LENGTH,
              MAX_NAME_LENGTH,
              NAME_PATTERN,
              BEFORE_LOGIN_NO_DAMAGE,
              BEFORE_LOGIN_CAN_TP_SPAWN,
              BEFORE_LOGIN_ALLOW_CHAT,
              BEFORE_LOGIN_BLINDING,
              BEFORE_LOGIN_EMPTY_BACKPACK,
              BEFORE_LOGIN_AUTO_KICK,
              BEFORE_LOGIN_COMMAND_WHITELIST,
              LOGIN_LOOPBACK_BYPASS,
              LOGIN_REENTER_INTERVAL,
              LOGIN_AFTER_LOGIN_BACK,
              LOGIN_DEATH_STATE_QUIT_RECORD,
              LOGIN_IP_REGISTER_LIMIT,
              LOGIN_IP_COUNT_LIMIT,
              LOGIN_SAME_IP_ENABLED,
              LOGIN_SAME_IP_TIMEOUT,
              TWO_FACTOR_ENABLED,
              TWO_FACTOR_ISSUER,
              TWO_FACTOR_DIGITS,
              TWO_FACTOR_PERIOD,
              TWO_FACTOR_RECOVERY_CODE_COUNT,
              TWO_FACTOR_MAX_ATTEMPTS,
              TWO_FACTOR_ATTEMPT_WINDOW,
              TWO_FACTOR_PENDING_TIMEOUT,
              BEDROCK_LOGIN_BYPASS,
              BEDROCK_FLOODGATE_PREFIX_PROTECT,
              SPAWN_LOCATION,
              DATABASE_MYSQL,
              DATABASE_HOST,
              DATABASE_PORT,
              DATABASE_NAME,
              DATABASE_USER,
              DATABASE_PASSWORD,
              EMAIL_ENABLED,
              EMAIL_ACCOUNT,
              EMAIL_PASSWORD,
              EMAIL_SMTP_HOST,
              EMAIL_SMTP_PORT,
              EMAIL_SSL_AUTH,
              EMAIL_FROM_NAME,
              PROXY_ENABLED,
              PROXY_HOST,
              PROXY_PORT,
              PROXY_AUTH_KEY,
              PROXY_LOGIN_SERVER_NAME));

  private ConfigKeys() {}

  /** 返回全部已登记配置键，供唯一性校验与文档生成使用。 */
  public static List<ConfigKey<?>> all() {
    return ALL;
  }
}
