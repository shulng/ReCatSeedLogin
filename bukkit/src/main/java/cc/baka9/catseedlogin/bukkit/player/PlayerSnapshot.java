package cc.baka9.catseedlogin.bukkit.player;

import java.util.Objects;
import java.util.UUID;

/** 登录旁路判定使用的纯 Java 玩家快照。 */
public final class PlayerSnapshot {
  private final String name;
  private final UUID uniqueId;
  private final String address;

  public PlayerSnapshot(String name, UUID uniqueId, String address) {
    this.name = name;
    this.uniqueId = uniqueId;
    this.address = normalizeAddress(address);
  }

  public String getName() {
    return name;
  }

  public UUID getUniqueId() {
    return uniqueId;
  }

  public String getAddress() {
    return address;
  }

  /** 空地址统一归一为 null，避免各调用点重复判空。 */
  private static String normalizeAddress(String address) {
    if (address == null || address.trim().isEmpty()) {
      return null;
    }
    return address.trim();
  }

  @Override
  public boolean equals(Object other) {
    if (this == other) {
      return true;
    }
    if (!(other instanceof PlayerSnapshot)) {
      return false;
    }
    PlayerSnapshot snapshot = (PlayerSnapshot) other;
    return Objects.equals(name, snapshot.name)
        && Objects.equals(uniqueId, snapshot.uniqueId)
        && Objects.equals(address, snapshot.address);
  }

  @Override
  public int hashCode() {
    return Objects.hash(name, uniqueId, address);
  }
}
