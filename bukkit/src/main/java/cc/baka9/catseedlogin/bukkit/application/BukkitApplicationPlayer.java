package cc.baka9.catseedlogin.bukkit.application;

import cc.baka9.catseedlogin.bukkit.platform.BukkitPlatformAdapter;
import java.util.UUID;
import org.bukkit.entity.Player;

/** 把 Bukkit Player 适配成应用服务可用的 {@link ApplicationPlayer}。 */
public final class BukkitApplicationPlayer implements ApplicationPlayer {
  private final Player player;

  public BukkitApplicationPlayer(Player player) {
    this.player = player;
  }

  public Player getPlayer() {
    return player;
  }

  @Override
  public String getName() {
    return player.getName();
  }

  @Override
  public UUID getUniqueId() {
    return player.getUniqueId();
  }

  @Override
  public String getAddress() {
    return BukkitPlatformAdapter.addressOf(player);
  }

  @Override
  public boolean isOnline() {
    return player.isOnline();
  }

  @Override
  public void sendMessage(String message) {
    player.sendMessage(message);
  }
}
