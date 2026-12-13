package cc.baka9.catseedlogin.bukkit.email;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** 内存中的验证码存储，按用途分组。 */
public final class EmailCodeStore {
  private final Map<EmailCode.Type, Map<String, EmailCode>> codes = new ConcurrentHashMap<>();

  public EmailCodeStore() {
    codes.put(EmailCode.Type.Bind, new ConcurrentHashMap<>());
    codes.put(EmailCode.Type.ResetPassword, new ConcurrentHashMap<>());
  }

  public EmailCode create(String name, String email, long durability, EmailCode.Type type) {
    purgeExpired();
    EmailCode code = new EmailCode(name, email, durability);
    map(type).put(name, code);
    return code;
  }

  public Optional<EmailCode> get(String name, EmailCode.Type type) {
    if (name == null || type == null) return Optional.empty();
    purgeExpired();
    return Optional.ofNullable(map(type).get(name));
  }

  public void remove(String name, EmailCode.Type type) {
    if (name != null && type != null) map(type).remove(name);
  }

  public void clear() {
    codes.values().forEach(Map::clear);
  }

  private Map<String, EmailCode> map(EmailCode.Type type) {
    return codes.get(type);
  }

  private void purgeExpired() {
    codes.values().forEach(map -> map.entrySet().removeIf(entry -> entry.getValue().isExpired()));
  }
}
