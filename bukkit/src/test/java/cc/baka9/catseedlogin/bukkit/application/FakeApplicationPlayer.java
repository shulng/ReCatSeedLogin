package cc.baka9.catseedlogin.bukkit.application;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** 应用服务测试用的纯 Java 玩家替身。 */
final class FakeApplicationPlayer implements ApplicationPlayer {
  private final String name;
  private final UUID uniqueId;
  private final String address;
  private boolean online = true;
  final List<String> messages = new ArrayList<>();

  FakeApplicationPlayer(String name) {
    this(name, "127.0.0.1");
  }

  FakeApplicationPlayer(String name, String address) {
    this.name = name;
    this.uniqueId = UUID.nameUUIDFromBytes(name.getBytes());
    this.address = address;
  }

  @Override
  public String getName() {
    return name;
  }

  @Override
  public UUID getUniqueId() {
    return uniqueId;
  }

  @Override
  public String getAddress() {
    return address;
  }

  @Override
  public boolean isOnline() {
    return online;
  }

  @Override
  public void sendMessage(String message) {
    messages.add(message);
  }

  void setOnline(boolean online) {
    this.online = online;
  }
}
