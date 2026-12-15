package cc.baka9.catseedlogin.bukkit.player;

import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.bukkit.twofactor.TwoFactorState;
import cc.baka9.catseedlogin.common.model.LoginPlayer;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** 在线登录会话。所有「玩家是否已登录」的判断都集中在这里。 */
public final class LoginSessions {
  private final LoginPolicySettings settings;
  private final PlayerCache cache;
  private final PlayerAccessPolicy accessPolicy;
  private final TwoFactorState twoFactorState;
  private final Set<String> loginPlayers = ConcurrentHashMap.newKeySet();

  public LoginSessions(
      LoginPolicySettings settings,
      PlayerCache cache,
      TwoFactorState twoFactorState,
      PlayerAccessPolicy accessPolicy) {
    this.settings = settings;
    this.cache = cache;
    this.twoFactorState = twoFactorState;
    this.accessPolicy = accessPolicy;
  }

  public void add(LoginPlayer player) {
    if (player != null) {
      loginPlayers.add(player.getName());
    }
  }

  public void remove(LoginPlayer player) {
    if (player != null) {
      remove(player.getName());
    }
  }

  public void remove(String name) {
    if (name != null) {
      loginPlayers.remove(name);
    }
  }

  public boolean isLogin(String name) {
    if (twoFactorState.isAwaitingTwoFactor(name)) {
      return false;
    }
    return accessPolicy.canBypassLogin(name) || loginPlayers.contains(name);
  }

  public boolean isRegister(String name) {
    return isBedrockLoginBypass(name) || cache.getIgnoreCase(name) != null;
  }

  /** 基岩版登录旁路：配置开关与 Floodgate 身份的统一判定入口。 */
  public boolean isBedrockLoginBypass(PlayerSnapshot player) {
    return settings.isBedrockLoginBypass() && accessPolicy.isFloodgatePlayer(player);
  }

  public boolean isBedrockLoginBypass(String name) {
    return settings.isBedrockLoginBypass() && accessPolicy.isFloodgatePlayer(name);
  }

  /** 本地回环登录旁路。 */
  public boolean isLoopbackLoginBypass(PlayerSnapshot player) {
    return settings.isLoopbackLoginBypass() && accessPolicy.isLoopbackPlayer(player);
  }

  /** 同 IP 历史登录旁路。 */
  public boolean isLoginWithSameIpBypass(PlayerSnapshot player) {
    return settings.isLoginWithSameIp() && accessPolicy.hasRecentStoredIp(player);
  }

  public boolean hasRecentStoredIp(PlayerSnapshot player) {
    return accessPolicy.hasRecentStoredIp(player);
  }

  public boolean isFloodgatePlayer(PlayerSnapshot player) {
    return accessPolicy.isFloodgatePlayer(player);
  }

  public List<String> getLoggedInNames() {
    return new ArrayList<>(loginPlayers);
  }

  public void recordExitTime(String name) {
    if (name == null) {
      return;
    }
    if (settings.getIpTimeout() != 0 && isLogin(name)) {
      accessPolicy.recordExitTime(name);
    }
  }

  public void onPlayerQuit(String name) {
    recordExitTime(name);
    twoFactorState.removePendingLogin(name);
  }

  public Long getLastLoginTime(String name) {
    LoginPlayer player = cache.getIgnoreCase(name);
    return player == null ? null : player.getLastAction();
  }
}
