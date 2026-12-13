package cc.baka9.catseedlogin.bukkit.twofactor;

import cc.baka9.catseedlogin.common.model.LoginPlayer;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** 两步验证的临时状态：待确认绑定、待验证登录、待重新绑定。 */
public final class TwoFactorState {
  private final Map<String, String> pendingBinds = new ConcurrentHashMap<>();
  private final Map<String, PendingLogin> pendingLogins = new ConcurrentHashMap<>();
  private final Map<String, Long> rebindRequired = new ConcurrentHashMap<>();

  public static final class PendingLogin {
    private final LoginPlayer loginPlayer;
    private final long timestamp;

    PendingLogin(LoginPlayer loginPlayer, long timestamp) {
      this.loginPlayer = loginPlayer;
      this.timestamp = timestamp;
    }

    public LoginPlayer getLoginPlayer() {
      return loginPlayer;
    }

    public long getTimestamp() {
      return timestamp;
    }
  }

  public void putPendingBind(String name, String secret) {
    if (name != null && secret != null) pendingBinds.put(name, secret);
  }

  public String getPendingBind(String name) {
    return name == null ? null : pendingBinds.get(name);
  }

  public String removePendingBind(String name) {
    return name == null ? null : pendingBinds.remove(name);
  }

  public boolean hasPendingBind(String name) {
    return name != null && pendingBinds.containsKey(name);
  }

  public void setPendingLogin(LoginPlayer player) {
    if (player != null)
      pendingLogins.put(player.getName(), new PendingLogin(player, System.currentTimeMillis()));
  }

  public PendingLogin getPendingLogin(String name) {
    return name == null ? null : pendingLogins.get(name);
  }

  public PendingLogin removePendingLogin(String name) {
    return name == null ? null : pendingLogins.remove(name);
  }

  public boolean isAwaitingTwoFactor(String name) {
    return name != null && pendingLogins.containsKey(name);
  }

  public void setRebindRequired(String name) {
    if (name != null) rebindRequired.put(name, System.currentTimeMillis());
  }

  public boolean isRebindRequired(String name) {
    return name != null && rebindRequired.containsKey(name);
  }

  public void removeRebindRequired(String name) {
    if (name != null) rebindRequired.remove(name);
  }

  public void clear() {
    pendingBinds.clear();
    pendingLogins.clear();
    rebindRequired.clear();
  }
}
