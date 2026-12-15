package cc.baka9.catseedlogin.bukkit.command.admin;

import cc.baka9.catseedlogin.bukkit.config.BukkitConfigManager;
import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.common.config.ConfigKey;
import cc.baka9.catseedlogin.common.config.ConfigKeys;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import java.util.function.BooleanSupplier;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** 配置项管理子命令：布尔开关、数字限制与登录出生点。 */
public final class AdminSettingsCommand implements AdminSubCommand {
  private final LoginPolicySettings settings;
  private final BukkitConfigManager configManager;
  private final Runnable reloadAction;

  public AdminSettingsCommand(
      LoginPolicySettings settings, BukkitConfigManager configManager, Runnable reloadAction) {
    this.settings = settings;
    this.configManager = configManager;
    this.reloadAction = reloadAction;
  }

  @Override
  public boolean execute(CommandSender sender, String[] args) {
    return deathStateQuitRecordLocation(sender, args)
        || canTpSpawnLocation(sender, args)
        || afterLoginBack(sender, args)
        || beforeLoginNoDamage(sender, args)
        || limitChineseID(sender, args)
        || bedrockLoginBypass(sender, args)
        || loginWithTheSameIp(sender, args)
        || loopbackLoginBypass(sender, args)
        || beforeLoginAllowChat(sender, args)
        || blindingBeforeLogin(sender, args)
        || autoKick(sender, args)
        || setReenterInterval(sender, args)
        || setIdLength(sender, args)
        || setIpCountLimit(sender, args)
        || setIpRegCountLimit(sender, args)
        || setSpawnLocation(sender, args);
  }

  private boolean deathStateQuitRecordLocation(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "deathStateQuitRecordLocation",
        new BoolSetting(
            ConfigKeys.LOGIN_DEATH_STATE_QUIT_RECORD,
            settings::isDeathStateQuitRecordLocation,
            "死亡状态退出游戏记录退出位置"));
  }

  private boolean canTpSpawnLocation(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "canTpSpawnLocation",
        new BoolSetting(
            ConfigKeys.BEFORE_LOGIN_CAN_TP_SPAWN,
            settings::isCanTpSpawnLocation,
            "登录之前强制在登陆地点"));
  }

  private boolean afterLoginBack(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "afterLoginBack",
        new BoolSetting(
            ConfigKeys.LOGIN_AFTER_LOGIN_BACK,
            settings::isAfterLoginBack,
            "登陆之后返回下线地点"));
  }

  private boolean beforeLoginNoDamage(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "beforeLoginNoDamage",
        new BoolSetting(
            ConfigKeys.BEFORE_LOGIN_NO_DAMAGE,
            settings::isBeforeLoginNoDamage,
            "登陆之前不受到伤害"));
  }

  private boolean limitChineseID(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "limitChineseID",
        new BoolSetting(
            ConfigKeys.LIMIT_CHINESE_ID,
            settings::isLimitChineseId,
            "限制中文游戏名"));
  }

  private boolean bedrockLoginBypass(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "bedrockLoginBypass",
        new BoolSetting(
            ConfigKeys.BEDROCK_LOGIN_BYPASS,
            settings::isBedrockLoginBypass,
            "基岩版玩家登录跳过"));
  }

  private boolean loginWithTheSameIp(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "LoginwiththesameIP",
        new BoolSetting(
            ConfigKeys.LOGIN_SAME_IP_ENABLED,
            settings::isLoginWithSameIp,
            "同IP玩家登录跳过"));
  }

  private boolean loopbackLoginBypass(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "loopbackLoginBypass",
        new BoolSetting(
            ConfigKeys.LOGIN_LOOPBACK_BYPASS,
            settings::isLoopbackLoginBypass,
            "本地回环地址登录跳过"));
  }

  private boolean beforeLoginAllowChat(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "beforeLoginAllowChat",
        new BoolSetting(
            ConfigKeys.BEFORE_LOGIN_ALLOW_CHAT,
            settings::isBeforeLoginAllowChat,
            "登陆之前允许发消息"));
  }

  private boolean blindingBeforeLogin(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "blindingBeforeLogin",
        new BoolSetting(
            ConfigKeys.BEFORE_LOGIN_BLINDING,
            settings::isBlindingBeforeLogin,
            "登陆之前失明效果"));
  }

  private boolean autoKick(CommandSender sender, String[] args) {
    if (args.length < 2 || !args[0].equalsIgnoreCase("setAutoKick")) return false;
    try {
      int value = Integer.parseInt(args[1]);
      configManager.set(ConfigKeys.BEFORE_LOGIN_AUTO_KICK, value);
      reloadAction.run();
      sender.sendMessage(
          value > 0
              ? MessageKey.ADMIN_AUTO_KICK_SET.get(value)
              : MessageKey.ADMIN_AUTO_KICK_DISABLED.get());
    } catch (NumberFormatException e) {
      sender.sendMessage(MessageKey.ADMIN_ENTER_NUMBER.get());
    }
    return true;
  }

  private boolean setReenterInterval(CommandSender sender, String[] args) {
    if (args.length < 2 || !args[0].equalsIgnoreCase("setReenterInterval")) return false;
    try {
      long value = Long.parseLong(args[1]);
      configManager.set(ConfigKeys.LOGIN_REENTER_INTERVAL, value);
      reloadAction.run();
      sender.sendMessage(MessageKey.ADMIN_REENTER_INTERVAL_SET.get(value));
    } catch (NumberFormatException e) {
      sender.sendMessage(MessageKey.ADMIN_ENTER_NUMBER.get());
    }
    return true;
  }

  private boolean setIdLength(CommandSender sender, String[] args) {
    if (args.length < 3 || !args[0].equalsIgnoreCase("setIdLength")) return false;
    try {
      int minLength = Integer.parseInt(args[1]);
      int maxLength = Integer.parseInt(args[2]);
      configManager.set(ConfigKeys.MIN_NAME_LENGTH, minLength);
      configManager.set(ConfigKeys.MAX_NAME_LENGTH, maxLength);
      reloadAction.run();
      sender.sendMessage(MessageKey.ADMIN_ID_LENGTH_SET.get(minLength, maxLength));
    } catch (NumberFormatException e) {
      sender.sendMessage(MessageKey.ADMIN_ENTER_NUMBER.get());
    }
    return true;
  }

  private boolean setIpCountLimit(CommandSender sender, String[] args) {
    if (args.length < 2 || !args[0].equalsIgnoreCase("setIpCountLimit")) return false;
    try {
      int value = Integer.parseInt(args[1]);
      configManager.set(ConfigKeys.LOGIN_IP_COUNT_LIMIT, value);
      reloadAction.run();
      sender.sendMessage(MessageKey.ADMIN_IP_LOGIN_LIMIT_SET.get(value));
    } catch (NumberFormatException e) {
      sender.sendMessage(MessageKey.ADMIN_ENTER_NUMBER.get());
    }
    return true;
  }

  private boolean setIpRegCountLimit(CommandSender sender, String[] args) {
    if (args.length < 2 || !args[0].equalsIgnoreCase("setIpRegCountLimit")) return false;
    try {
      int value = Integer.parseInt(args[1]);
      configManager.set(ConfigKeys.LOGIN_IP_REGISTER_LIMIT, value);
      reloadAction.run();
      sender.sendMessage(MessageKey.ADMIN_IP_REG_LIMIT_SET.get(value));
    } catch (NumberFormatException e) {
      sender.sendMessage(MessageKey.ADMIN_ENTER_NUMBER.get());
    }
    return true;
  }

  private boolean setSpawnLocation(CommandSender sender, String[] args) {
    if (args.length == 0 || !args[0].equalsIgnoreCase("setSpawnLocation")) return false;
    if (!(sender instanceof Player)) {
      sender.sendMessage(MessageKey.CANNOT_USE_FROM_CONSOLE.get());
      return true;
    }
    configManager.setSpawnLocation(((Player) sender).getLocation());
    reloadAction.run();
    sender.sendMessage(MessageKey.SPAWN_LOCATION_SET_MSG.get());
    return true;
  }

  private boolean toggle(CommandSender sender, String[] args, String key, BoolSetting setting) {
    if (args.length == 0 || !args[0].equalsIgnoreCase(key)) return false;
    try {
      boolean value = !setting.getter.getAsBoolean();
      configManager.set(setting.key, value);
      reloadAction.run();
      sender.sendMessage(
          value
              ? MessageKey.ADMIN_TOGGLE_ON.get(setting.label)
              : MessageKey.ADMIN_TOGGLE_OFF.get(setting.label));
    } catch (Exception e) {
      sender.sendMessage(MessageKey.ADMIN_SET_FAILED.get(e.getMessage()));
    }
    return true;
  }

  private static final class BoolSetting {
    final ConfigKey<Boolean> key;
    final BooleanSupplier getter;
    final String label;

    BoolSetting(ConfigKey<Boolean> key, BooleanSupplier getter, String label) {
      this.key = key;
      this.getter = getter;
      this.label = label;
    }
  }
}
