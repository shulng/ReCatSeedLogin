package cc.baka9.catseedlogin.bukkit.command;

import cc.baka9.catseedlogin.bukkit.config.Settings;
import cc.baka9.catseedlogin.bukkit.location.LocationService;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.bukkit.protocol.ProtocolBridge;
import cc.baka9.catseedlogin.bukkit.scheduling.PluginScheduler;
import cc.baka9.catseedlogin.bukkit.util.PasswordHelper;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.repository.AccountRepository;
import cc.baka9.catseedlogin.common.util.Crypt;
import cc.baka9.catseedlogin.common.util.ValidationUtil;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** 修改密码指令。 */
public final class CommandChangePassword implements CommandExecutor {
  private final Settings settings;
  private final PlayerCache cache;
  private final LoginSessions sessions;
  private final AccountRepository accounts;
  private final LocationService locations;
  private final ProtocolBridge protocol;
  private final PluginScheduler scheduler;

  public CommandChangePassword(
      Settings settings,
      PlayerCache cache,
      LoginSessions sessions,
      AccountRepository accounts,
      LocationService locations,
      ProtocolBridge protocol,
      PluginScheduler scheduler) {
    this.settings = settings;
    this.cache = cache;
    this.sessions = sessions;
    this.accounts = accounts;
    this.locations = locations;
    this.protocol = protocol;
    this.scheduler = scheduler;
  }

  @Override
  public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
    if (args.length != 3 || !(sender instanceof Player)) {
      return false;
    }
    Player player = (Player) sender;
    String name = player.getName();
    if (settings.isBedrockLoginBypass() && sessions.accessPolicy().isFloodgatePlayer(player)) {
      return true;
    }
    LoginPlayer loginPlayer = cache.getIgnoreCase(name);
    if (loginPlayer == null) {
      sender.sendMessage(MessageKey.CHANGEPASSWORD_NOREGISTER.get());
      return true;
    }
    if (!sessions.isLogin(name)) {
      sender.sendMessage(MessageKey.CHANGEPASSWORD_NOLOGIN.get());
      return true;
    }
    if (!Crypt.match(name, args[0], loginPlayer.getPassword().trim())) {
      sender.sendMessage(MessageKey.CHANGEPASSWORD_OLDPASSWORD_INCORRECT.get());
      return true;
    }
    if (!args[1].equals(args[2])) {
      sender.sendMessage(MessageKey.CHANGEPASSWORD_PASSWORD_CONFIRM_FAIL.get());
      return true;
    }
    if (ValidationUtil.isPasswordTooSimple(args[1])) {
      sender.sendMessage(MessageKey.COMMON_PASSWORD_SO_SIMPLE.get());
      return true;
    }
    if (!cache.isLoaded()) {
      return true;
    }
    sender.sendMessage(MessageKey.CHANGING_PASSWORD.get());
    scheduler.runTaskAsync(() -> executePasswordChange(sender, player, loginPlayer, args[1]));
    return true;
  }

  private void executePasswordChange(
      CommandSender sender, Player player, LoginPlayer loginPlayer, String newPassword) {
    try {
      LoginPlayer copy = PasswordHelper.updatePassword(loginPlayer, newPassword);
      accounts.update(copy);
      cache.refresh(copy.getName());
      sessions.remove(loginPlayer);
      scheduler.runTask(() -> notifyChangeSuccess(sender, player));
    } catch (Exception e) {
      e.printStackTrace();
      sender.sendMessage(MessageKey.INTERNAL_ERROR.get());
    }
  }

  private void notifyChangeSuccess(CommandSender sender, Player player) {
    Player online = Bukkit.getPlayer(player.getUniqueId());
    if (online == null || !online.isOnline()) {
      return;
    }
    online.sendMessage(MessageKey.CHANGEPASSWORD_SUCCESS.get());
    locations.saveAsync(online);
    if (!settings.isCanTpSpawnLocation()) {
      return;
    }
    scheduler.teleport(online, locations.spawnLocation());
    if (protocol.isAvailable()) {
      protocol.sendBlankInventory(online);
    }
  }
}
