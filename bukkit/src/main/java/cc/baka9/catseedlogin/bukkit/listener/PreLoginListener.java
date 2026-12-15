package cc.baka9.catseedlogin.bukkit.listener;

import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import cc.baka9.catseedlogin.bukkit.player.PlayerCache;
import cc.baka9.catseedlogin.bukkit.platform.FloodgateGateway;
import cc.baka9.catseedlogin.bukkit.platform.PlayerDirectory;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerPreLoginEvent;

/** 登录前的名称格式、账号状态与同 IP 数量检查。 */
public final class PreLoginListener implements Listener {
  private final LoginPolicySettings settings;
  private final PlayerCache cache;
  private final LoginSessions sessions;
  private final PlayerDirectory players;
  private final FloodgateGateway floodgate;
  private final MessageResolver messageResolver;

  public PreLoginListener(
      LoginPolicySettings settings,
      PlayerCache cache,
      LoginSessions sessions,
      PlayerDirectory players,
      FloodgateGateway floodgate,
      MessageResolver messageResolver) {
    this.settings = settings;
    this.cache = cache;
    this.sessions = sessions;
    this.players = players;
    this.floodgate = floodgate;
    this.messageResolver = messageResolver;
  }

  @EventHandler
  public void onNameValidation(AsyncPlayerPreLoginEvent event) {
    String name = event.getName();
    if (settings.isLimitChineseId() && !name.matches(settings.getNamePattern())) {
      event.disallow(
          AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
          messageResolver.resolve(MessageKey.INVALID_NAME_PATTERN));
      return;
    }
    if (checkFloodgatePrefixProtect(event, name)) return;
    if (name.length() < settings.getMinLengthId()) {
      event.disallow(
          AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
          messageResolver.resolve(MessageKey.NAME_TOO_SHORT, settings.getMinLengthId()));
    } else if (name.length() > settings.getMaxLengthId()) {
      event.disallow(
          AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
          messageResolver.resolve(MessageKey.NAME_TOO_LONG, settings.getMaxLengthId()));
    }
  }

  @EventHandler
  public void onAccountCheck(AsyncPlayerPreLoginEvent event) {
    if (!cache.isLoaded()) {
      event.disallow(
          AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
          messageResolver.resolve(MessageKey.CACHE_NOT_INITIALIZED));
      return;
    }
    String name = event.getName();
    LoginPlayer loginPlayer = cache.getIgnoreCase(name);
    if (loginPlayer == null) return;
    if (!loginPlayer.getName().equals(name)) {
      event.disallow(
          AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
          messageResolver.resolve(MessageKey.NAME_CASE_MISMATCH, loginPlayer.getName()));
      return;
    }
    if (sessions.isLogin(name)) {
      event.disallow(
          AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
          messageResolver.resolve(MessageKey.PLAYER_ALREADY_ONLINE_ONLINE, loginPlayer.getName()));
      return;
    }
    String hostAddress = event.getAddress().getHostAddress();
    long count =
        players.getOnlinePlayers().stream()
            .filter(player -> {
              try {
                return player.getAddress() != null
                    && player.getAddress().getAddress().getHostAddress().equals(hostAddress);
              } catch (Exception e) {
                return false;
              }
            })
            .count();
    if (!event.getAddress().isLoopbackAddress() && count >= settings.getIpCountLimit()) {
      event.disallow(
          AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
          messageResolver.resolve(MessageKey.TOO_MANY_SAME_IP));
    }
  }

  private boolean checkFloodgatePrefixProtect(AsyncPlayerPreLoginEvent event, String name) {
    if (!settings.isFloodgatePrefixProtect() || !floodgate.isAvailable()) {
      return false;
    }
    try {
      String prefix = floodgate.getPlayerPrefix();
      if (name.toLowerCase().startsWith(prefix.toLowerCase())
          && !floodgate.isFloodgatePlayer(event.getUniqueId())) {
        event.disallow(
            AsyncPlayerPreLoginEvent.Result.KICK_OTHER,
            messageResolver.resolve(MessageKey.ILLEGAL_BEDROCK_NAME, prefix));
        return true;
      }
    } catch (Exception e) {
      e.printStackTrace();
    }
    return false;
  }
}
