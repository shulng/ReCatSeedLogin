package cc.baka9.catseedlogin.bukkit;

import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import org.bukkit.Bukkit;

/** 对外 API。实例通过 Bukkit ServicesManager 注册，静态方法仅为旧调用方保留。 */
public final class CatSeedLoginAPI {
  private final LoginSessions sessions;

  public CatSeedLoginAPI(LoginSessions sessions) {
    this.sessions = sessions;
  }

  public boolean isLoggedIn(String name) {
    return sessions.isLogin(name);
  }

  public boolean isRegistered(String name) {
    return sessions.isRegister(name);
  }

  public Long getLastLogin(String name) {
    return sessions.getLastLoginTime(name);
  }

  private static CatSeedLoginAPI api() {
    return Bukkit.getServicesManager().load(CatSeedLoginAPI.class);
  }

  public static boolean isLogin(String name) {
    CatSeedLoginAPI api = api();
    return api != null && api.isLoggedIn(name);
  }

  public static boolean isRegister(String name) {
    CatSeedLoginAPI api = api();
    return api != null && api.isRegistered(name);
  }

  public static Long getLastLoginTime(String name) {
    CatSeedLoginAPI api = api();
    return api == null ? null : api.getLastLogin(name);
  }
}
