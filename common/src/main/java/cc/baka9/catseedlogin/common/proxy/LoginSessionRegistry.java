package cc.baka9.catseedlogin.common.proxy;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** 代理端登录会话注册表，Bungee 与 Velocity 共用。 */
public final class LoginSessionRegistry {
  /** 归一化名称 → 玩家原始名称，保证大小写不敏感的同时保留展示名。 */
  private final Map<String, String> loggedIn = new ConcurrentHashMap<>();

  public void add(String name) {
    if (name != null) {
      loggedIn.put(normalize(name), name);
    }
  }

  public void remove(String name) {
    if (name != null) {
      loggedIn.remove(normalize(name));
    }
  }

  public boolean contains(String name) {
    return name != null && loggedIn.containsKey(normalize(name));
  }

  public int size() {
    return loggedIn.size();
  }

  public Set<String> snapshot() {
    return Collections.unmodifiableSet(new LinkedHashSet<>(loggedIn.values()));
  }

  public void clear() {
    loggedIn.clear();
  }

  private static String normalize(String name) {
    return name.toLowerCase(Locale.ROOT);
  }
}
