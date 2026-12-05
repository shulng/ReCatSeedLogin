package cc.baka9.catseedlogin.bukkit.command.admin;

import cc.baka9.catseedlogin.bukkit.Config;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** 配置项管理子命令：布尔开关、数字限制与登录出生点。 */
public final class AdminSettingsCommand implements AdminSubCommand {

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
            () -> Config.Settings.DeathStateQuitRecordLocation,
            v -> Config.Settings.DeathStateQuitRecordLocation = v,
            "死亡状态退出游戏记录退出位置"));
  }

  private boolean canTpSpawnLocation(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "canTpSpawnLocation",
        new BoolSetting(
            () -> Config.Settings.CanTpSpawnLocation,
            v -> Config.Settings.CanTpSpawnLocation = v,
            "登录之前强制在登陆地点"));
  }

  private boolean afterLoginBack(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "afterLoginBack",
        new BoolSetting(
            () -> Config.Settings.AfterLoginBack,
            v -> Config.Settings.AfterLoginBack = v,
            "登陆之后返回下线地点"));
  }

  private boolean beforeLoginNoDamage(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "beforeLoginNoDamage",
        new BoolSetting(
            () -> Config.Settings.BeforeLoginNoDamage,
            v -> Config.Settings.BeforeLoginNoDamage = v,
            "登陆之前不受到伤害"));
  }

  private boolean limitChineseID(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "limitChineseID",
        new BoolSetting(
            () -> Config.Settings.LimitChineseID,
            v -> Config.Settings.LimitChineseID = v,
            "限制中文游戏名"));
  }

  private boolean bedrockLoginBypass(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "bedrockLoginBypass",
        new BoolSetting(
            () -> Config.Settings.BedrockLoginBypass,
            v -> Config.Settings.BedrockLoginBypass = v,
            "基岩版玩家登录跳过"));
  }

  private boolean loginWithTheSameIp(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "LoginwiththesameIP",
        new BoolSetting(
            () -> Config.Settings.LoginwiththesameIP,
            v -> Config.Settings.LoginwiththesameIP = v,
            "同IP玩家登录跳过"));
  }

  private boolean loopbackLoginBypass(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "loopbackLoginBypass",
        new BoolSetting(
            () -> Config.Settings.LoopbackLoginBypass,
            v -> Config.Settings.LoopbackLoginBypass = v,
            "本地回环地址登录跳过"));
  }

  private boolean beforeLoginAllowChat(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "beforeLoginAllowChat",
        new BoolSetting(
            () -> Config.Settings.BeforeLoginAllowChat,
            v -> Config.Settings.BeforeLoginAllowChat = v,
            "登陆之前允许发消息"));
  }

  private boolean blindingBeforeLogin(CommandSender sender, String[] args) {
    return toggle(
        sender,
        args,
        "blindingBeforeLogin",
        new BoolSetting(
            () -> Config.Settings.BlindingBeforeLogin,
            v -> Config.Settings.BlindingBeforeLogin = v,
            "登陆之前失明效果"));
  }

  private boolean autoKick(CommandSender sender, String[] args) {
    if (args.length < 2 || !args[0].equalsIgnoreCase("setAutoKick")) return false;
    try {
      Config.Settings.AutoKick = Integer.parseInt(args[1]);
      Config.Settings.save();
      sender.sendMessage(
          Config.Settings.AutoKick > 0
              ? MessageKey.ADMIN_AUTO_KICK_SET.get(Config.Settings.AutoKick)
              : MessageKey.ADMIN_AUTO_KICK_DISABLED.get());
    } catch (NumberFormatException e) {
      sender.sendMessage(MessageKey.ADMIN_ENTER_NUMBER.get());
    }
    return true;
  }

  private boolean setReenterInterval(CommandSender sender, String[] args) {
    if (args.length < 2 || !args[0].equalsIgnoreCase("setReenterInterval")) return false;
    try {
      Config.Settings.ReenterInterval = Long.parseLong(args[1]);
      Config.Settings.save();
      sender.sendMessage(
          MessageKey.ADMIN_REENTER_INTERVAL_SET.get(Config.Settings.ReenterInterval));
    } catch (NumberFormatException e) {
      sender.sendMessage(MessageKey.ADMIN_ENTER_NUMBER.get());
    }
    return true;
  }

  private boolean setIdLength(CommandSender sender, String[] args) {
    if (args.length < 3 || !args[0].equalsIgnoreCase("setIdLength")) return false;
    try {
      Config.Settings.MinLengthID = Integer.parseInt(args[1]);
      Config.Settings.MaxLengthID = Integer.parseInt(args[2]);
      Config.Settings.save();
      sender.sendMessage(
          MessageKey.ADMIN_ID_LENGTH_SET.get(
              Config.Settings.MinLengthID, Config.Settings.MaxLengthID));
    } catch (NumberFormatException e) {
      sender.sendMessage(MessageKey.ADMIN_ENTER_NUMBER.get());
    }
    return true;
  }

  private boolean setIpCountLimit(CommandSender sender, String[] args) {
    if (args.length < 2 || !args[0].equalsIgnoreCase("setIpCountLimit")) return false;
    try {
      Config.Settings.IpCountLimit = Integer.parseInt(args[1]);
      Config.Settings.save();
      sender.sendMessage(MessageKey.ADMIN_IP_LOGIN_LIMIT_SET.get(Config.Settings.IpCountLimit));
    } catch (NumberFormatException e) {
      sender.sendMessage(MessageKey.ADMIN_ENTER_NUMBER.get());
    }
    return true;
  }

  private boolean setIpRegCountLimit(CommandSender sender, String[] args) {
    if (args.length < 2 || !args[0].equalsIgnoreCase("setIpRegCountLimit")) return false;
    try {
      Config.Settings.IpRegisterCountLimit = Integer.parseInt(args[1]);
      Config.Settings.save();
      sender.sendMessage(
          MessageKey.ADMIN_IP_REG_LIMIT_SET.get(Config.Settings.IpRegisterCountLimit));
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
    Config.Settings.SpawnLocation = ((Player) sender).getLocation();
    Config.Settings.save();
    sender.sendMessage(MessageKey.SPAWN_LOCATION_SET_MSG.get());
    return true;
  }

  private boolean toggle(CommandSender sender, String[] args, String key, BoolSetting setting) {
    if (args.length == 0 || !args[0].equalsIgnoreCase(key)) return false;
    try {
      setting.setter.accept(!setting.getter.getAsBoolean());
      Config.Settings.save();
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
