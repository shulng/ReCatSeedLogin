package cc.baka9.catseedlogin.bukkit.command.admin;

import cc.baka9.catseedlogin.bukkit.command.admin.AdminSettingsTable.BooleanSetting;
import cc.baka9.catseedlogin.bukkit.command.admin.AdminSettingsTable.NumericSetting;
import cc.baka9.catseedlogin.bukkit.config.BukkitConfigManager;
import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.common.config.ConfigKey;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** 配置项管理子命令：布尔开关、数字限制与登录出生点。 */
public final class AdminSettingsCommand implements AdminSubCommand {
  private final LoginPolicySettings settings;
  private final ConfigWriter configWriter;
  private final Runnable reloadAction;
  private final MessageResolver messageResolver;

  public AdminSettingsCommand(
      LoginPolicySettings settings,
      BukkitConfigManager configManager,
      Runnable reloadAction,
      MessageResolver messageResolver) {
    this(settings, new BukkitConfigWriter(configManager), reloadAction, messageResolver);
  }

  AdminSettingsCommand(
      LoginPolicySettings settings,
      ConfigWriter configWriter,
      Runnable reloadAction,
      MessageResolver messageResolver) {
    this.settings = settings;
    this.configWriter = configWriter;
    this.reloadAction = reloadAction;
    this.messageResolver = messageResolver;
  }

  @Override
  public boolean execute(CommandSender sender, String[] args) {
    for (BooleanSetting setting : AdminSettingsTable.BOOLEAN_SETTINGS) {
      if (toggle(sender, args, setting)) return true;
    }
    for (NumericSetting setting : AdminSettingsTable.NUMERIC_SETTINGS) {
      if (setNumber(sender, args, setting)) return true;
    }
    return setSpawnLocation(sender, args);
  }

  private boolean toggle(CommandSender sender, String[] args, BooleanSetting setting) {
    if (args.length == 0 || !args[0].equalsIgnoreCase(setting.name)) return false;
    try {
      boolean value = !setting.getter.test(settings);
      configWriter.set(setting.key, value);
      reloadAction.run();
      sender.sendMessage(
          messageResolver.resolve(
              value ? MessageKey.ADMIN_TOGGLE_ON : MessageKey.ADMIN_TOGGLE_OFF, setting.label));
    } catch (Exception e) {
      sender.sendMessage(messageResolver.resolve(MessageKey.ADMIN_SET_FAILED, e.getMessage()));
    }
    return true;
  }

  private boolean setNumber(CommandSender sender, String[] args, NumericSetting setting) {
    if (args.length < setting.minArgs || !args[0].equalsIgnoreCase(setting.name)) return false;
    try {
      Object[] values = new Object[setting.keys.size()];
      for (int i = 0; i < values.length; i++) {
        values[i] = setting.kind.parse(args[i + 1]);
      }
      for (int i = 0; i < values.length; i++) {
        setConfig(setting.keys.get(i), values[i]);
      }
      reloadAction.run();
      sender.sendMessage(messageResolver.resolve(setting.messageFor(values), values));
    } catch (NumberFormatException e) {
      sender.sendMessage(messageResolver.resolve(MessageKey.ADMIN_ENTER_NUMBER));
    }
    return true;
  }

  @SuppressWarnings("unchecked")
  private void setConfig(ConfigKey<?> key, Object value) {
    configWriter.set((ConfigKey<Object>) key, value);
  }

  private boolean setSpawnLocation(CommandSender sender, String[] args) {
    if (args.length == 0 || !args[0].equalsIgnoreCase("setSpawnLocation")) return false;
    if (!(sender instanceof Player)) {
      sender.sendMessage(messageResolver.resolve(MessageKey.CANNOT_USE_FROM_CONSOLE));
      return true;
    }
    configWriter.setSpawnLocation(((Player) sender).getLocation());
    reloadAction.run();
    sender.sendMessage(messageResolver.resolve(MessageKey.SPAWN_LOCATION_SET_MSG));
    return true;
  }

  interface ConfigWriter {
    <T> void set(ConfigKey<T> key, T value);

    void setSpawnLocation(Location location);
  }

  private static final class BukkitConfigWriter implements ConfigWriter {
    private final BukkitConfigManager configManager;

    BukkitConfigWriter(BukkitConfigManager configManager) {
      this.configManager = configManager;
    }

    @Override
    public <T> void set(ConfigKey<T> key, T value) {
      configManager.set(key, value);
    }

    @Override
    public void setSpawnLocation(Location location) {
      configManager.setSpawnLocation(location);
    }
  }
}
