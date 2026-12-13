package cc.baka9.catseedlogin.bukkit.command.admin;

import cc.baka9.catseedlogin.bukkit.config.Settings;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** 配置项管理子命令：布尔开关、数字限制与登录出生点。 */
public final class AdminSettingsCommand implements AdminSubCommand {
  private final Settings settings;

  public AdminSettingsCommand(Settings settings) {
    this.settings = settings;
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
            settings::isDeathStateQuitRecordLocation,
            settings::setDeathStateQuitRecordLocation,
            "死亡状态退出游戏记录退出位置"));
  }

  private boolean canTpSpawnLocation(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "canTpSpawnLocation",
        new BoolSetting(
            settings::isCanTpSpawnLocation, settings::setCanTpSpawnLocation, "登录之前强制在登陆地点"));
  }

  private boolean afterLoginBack(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "afterLoginBack",
        new BoolSetting(settings::isAfterLoginBack, settings::setAfterLoginBack, "登陆之后返回下线地点"));
  }

  private boolean beforeLoginNoDamage(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "beforeLoginNoDamage",
        new BoolSetting(
            settings::isBeforeLoginNoDamage, settings::setBeforeLoginNoDamage, "登陆之前不受到伤害"));
  }

  private boolean limitChineseID(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "limitChineseID",
        new BoolSetting(settings::isLimitChineseId, settings::setLimitChineseId, "限制中文游戏名"));
  }

  private boolean bedrockLoginBypass(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "bedrockLoginBypass",
        new BoolSetting(
            settings::isBedrockLoginBypass, settings::setBedrockLoginBypass, "基岩版玩家登录跳过"));
  }

  private boolean loginWithTheSameIp(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "LoginwiththesameIP",
        new BoolSetting(settings::isLoginWithSameIp, settings::setLoginWithSameIp, "同IP玩家登录跳过"));
  }

  private boolean loopbackLoginBypass(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "loopbackLoginBypass",
        new BoolSetting(
            settings::isLoopbackLoginBypass, settings::setLoopbackLoginBypass, "本地回环地址登录跳过"));
  }

  private boolean beforeLoginAllowChat(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "beforeLoginAllowChat",
        new BoolSetting(
            settings::isBeforeLoginAllowChat, settings::setBeforeLoginAllowChat, "登陆之前允许发消息"));
  }

  private boolean blindingBeforeLogin(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "blindingBeforeLogin",
        new BoolSetting(
            settings::isBlindingBeforeLogin, settings::setBlindingBeforeLogin, "登陆之前失明效果"));
  }

  private boolean autoKick(CommandSender sender, String[] args) {
    if (args.length < 2 || !args[0].equalsIgnoreCase("setAutoKick")) return false;
    try {
      settings.setAutoKick(Integer.parseInt(args[1]));
      settings.save();
      sender.sendMessage(
          settings.getAutoKick() > 0
              ? MessageKey.ADMIN_AUTO_KICK_SET.get(settings.getAutoKick())
              : MessageKey.ADMIN_AUTO_KICK_DISABLED.get());
    } catch (NumberFormatException e) {
      sender.sendMessage(MessageKey.ADMIN_ENTER_NUMBER.get());
    }
    return true;
  }

  private boolean setReenterInterval(CommandSender sender, String[] args) {
    if (args.length < 2 || !args[0].equalsIgnoreCase("setReenterInterval")) return false;
    try {
      settings.setReenterInterval(Long.parseLong(args[1]));
      settings.save();
      sender.sendMessage(MessageKey.ADMIN_REENTER_INTERVAL_SET.get(settings.getReenterInterval()));
    } catch (NumberFormatException e) {
      sender.sendMessage(MessageKey.ADMIN_ENTER_NUMBER.get());
    }
    return true;
  }

  private boolean setIdLength(CommandSender sender, String[] args) {
    if (args.length < 3 || !args[0].equalsIgnoreCase("setIdLength")) return false;
    try {
      settings.setMinLengthId(Integer.parseInt(args[1]));
      settings.setMaxLengthId(Integer.parseInt(args[2]));
      settings.save();
      sender.sendMessage(
          MessageKey.ADMIN_ID_LENGTH_SET.get(settings.getMinLengthId(), settings.getMaxLengthId()));
    } catch (NumberFormatException e) {
      sender.sendMessage(MessageKey.ADMIN_ENTER_NUMBER.get());
    }
    return true;
  }

  private boolean setIpCountLimit(CommandSender sender, String[] args) {
    if (args.length < 2 || !args[0].equalsIgnoreCase("setIpCountLimit")) return false;
    try {
      settings.setIpCountLimit(Integer.parseInt(args[1]));
      settings.save();
      sender.sendMessage(MessageKey.ADMIN_IP_LOGIN_LIMIT_SET.get(settings.getIpCountLimit()));
    } catch (NumberFormatException e) {
      sender.sendMessage(MessageKey.ADMIN_ENTER_NUMBER.get());
    }
    return true;
  }

  private boolean setIpRegCountLimit(CommandSender sender, String[] args) {
    if (args.length < 2 || !args[0].equalsIgnoreCase("setIpRegCountLimit")) return false;
    try {
      settings.setIpRegisterCountLimit(Integer.parseInt(args[1]));
      settings.save();
      sender.sendMessage(MessageKey.ADMIN_IP_REG_LIMIT_SET.get(settings.getIpRegisterCountLimit()));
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
    settings.setSpawnLocation(((Player) sender).getLocation());
    settings.save();
    sender.sendMessage(MessageKey.SPAWN_LOCATION_SET_MSG.get());
    return true;
  }

  private boolean toggle(CommandSender sender, String[] args, String key, BoolSetting setting) {
    if (args.length == 0 || !args[0].equalsIgnoreCase(key)) return false;
    try {
      setting.setter.accept(!setting.getter.getAsBoolean());
      settings.save();
      sender.sendMessage(
          setting.getter.getAsBoolean()
              ? MessageKey.ADMIN_TOGGLE_ON.get(setting.label)
              : MessageKey.ADMIN_TOGGLE_OFF.get(setting.label));
    } catch (Exception e) {
      sender.sendMessage(MessageKey.ADMIN_SET_FAILED.get(e.getMessage()));
    }
    return true;
  }

  private static final class BoolSetting {
    final BooleanSupplier getter;
    final Consumer<Boolean> setter;
    final String label;

    BoolSetting(BooleanSupplier getter, Consumer<Boolean> setter, String label) {
      this.getter = getter;
      this.setter = setter;
      this.label = label;
    }
  }
}
