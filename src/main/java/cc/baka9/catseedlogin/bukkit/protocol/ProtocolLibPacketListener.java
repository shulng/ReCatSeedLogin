package cc.baka9.catseedlogin.bukkit.protocol;

import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketEvent;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/** 未登录玩家的背包窗口包拦截。 */
public final class ProtocolLibPacketListener extends PacketAdapter {
  private final LoginSessions sessions;

  public ProtocolLibPacketListener(Plugin plugin, LoginSessions sessions) {
    super(
        plugin,
        ListenerPriority.HIGHEST,
        PacketType.Play.Server.SET_SLOT,
        PacketType.Play.Server.WINDOW_ITEMS);
    this.sessions = sessions;
  }

  @Override
  public void onPacketSending(PacketEvent event) {
    Player player = event.getPlayer();
    if (player == null || sessions.isLogin(player.getName())) return;
    if (event.getPacket().getIntegers().read(0) == 0) {
      event.setCancelled(true);
    }
  }
}
