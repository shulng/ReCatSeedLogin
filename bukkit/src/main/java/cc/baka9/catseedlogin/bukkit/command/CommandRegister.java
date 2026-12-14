package cc.baka9.catseedlogin.bukkit.command;

import cc.baka9.catseedlogin.bukkit.config.Settings;
import cc.baka9.catseedlogin.bukkit.event.CatSeedPlayerRegisterEvent;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.bukkit.scheduling.PluginScheduler;
import cc.baka9.catseedlogin.bukkit.util.PasswordHelper;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.repository.AccountRepository;
import cc.baka9.catseedlogin.common.util.ValidationUtil;
import java.util.List;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

/** 注册指令。只负责参数校验与编排，持久化交给 Repository。 */
public final class CommandRegister implements CommandExecutor {
  private final Settings settings;
  private final PlayerCache cache;
  private final LoginSessions sessions;
  private final AccountRepository accounts;
  private final PluginScheduler scheduler;

  public CommandRegister(
      Settings settings,
      PlayerCache cache,
      LoginSessions sessions,
      AccountRepository accounts,
      PluginScheduler scheduler) {
    this.settings = settings;
    this.cache = cache;
    this.sessions = sessions;
    this.accounts = accounts;
    this.scheduler = scheduler;
  }

  @Override
  public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
    if (args.length != 2 || !(sender instanceof Player)) {
      return false;
    }
    Player player = (Player) sender;
    String name = sender.getName();
    if (!canRegister(player, name)) {
      return true;
    }
    if (!args[0].equals(args[1])) {
      sender.sendMessage(MessageKey.REGISTER_PASSWORD_CONFIRM_FAIL.get());
      return true;
    }
    if (ValidationUtil.isPasswordTooSimple(args[0])) {
      sender.sendMessage(MessageKey.COMMON_PASSWORD_SO_SIMPLE.get());
      return true;
    }
    if (!cache.isLoaded()) {
      return true;
    }
    sender.sendMessage(MessageKey.REGISTERING.get());
    registerPlayerAsync(player, name, args[0]);
    return true;
  }

  private boolean canRegister(Player player, String name) {
    if (settings.isBedrockLoginBypass() && sessions.accessPolicy().isFloodgatePlayer(player)) {
      return false;
    }
    if (sessions.isLogin(name)) {
      player.sendMessage(MessageKey.REGISTER_AFTER_LOGIN_ALREADY.get());
      return false;
    }
    if (sessions.isRegister(name)) {
      player.sendMessage(MessageKey.REGISTER_BEFORE_LOGIN_ALREADY.get());
      return false;
    }
    return true;
  }

  private void registerPlayerAsync(Player player, String name, String password) {
    String currentIp = cc.baka9.catseedlogin.bukkit.player.PlayerAccessPolicy.playerIp(player);
    if (currentIp == null) {
      player.sendMessage(MessageKey.INTERNAL_ERROR.get());
      return;
    }
    boolean loopback = ValidationUtil.isLoopbackAddress(currentIp);
    scheduler.runTaskAsync(() -> {
      try {
        processRegistration(player, name, password, currentIp, loopback);
      } catch (Exception e) {
        e.printStackTrace();
        player.sendMessage(MessageKey.INTERNAL_ERROR.get());
      }
    });
  }

  private void processRegistration(
      Player player, String name, String password, String currentIp, boolean loopback) {
    List<LoginPlayer> sameIpPlayers = accounts.findByIp(currentIp);
    if (!loopback && sameIpPlayers.size() >= settings.getIpRegisterCountLimit()) {
      player.sendMessage(
          MessageKey.REGISTER_MORE
              .get()
              .replace("{count}", String.valueOf(sameIpPlayers.size()))
              .replace(
                  "{accounts}",
                  String.join(
                      ", ",
                      sameIpPlayers.stream().map(LoginPlayer::getName).toArray(String[]::new))));
      return;
    }
    LoginPlayer loginPlayer = PasswordHelper.registerNewPlayer(name, password);
    accounts.add(loginPlayer);
    cache.refresh(loginPlayer.getName());
    sessions.add(loginPlayer);
    scheduler.runTask(() -> {
      CatSeedPlayerRegisterEvent event = new CatSeedPlayerRegisterEvent(Bukkit.getPlayer(name));
      Bukkit.getServer().getPluginManager().callEvent(event);
    });
    player.sendMessage(MessageKey.REGISTER_SUCCESS.get());
    scheduler.updateInventory(player);
    sessions.recordCurrentIp(player, loginPlayer);
  }
}
