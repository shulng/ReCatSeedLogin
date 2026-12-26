package cc.baka9.catseedlogin.bukkit.protocol;

import cc.baka9.catseedlogin.bukkit.config.Settings;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.ListenerPriority;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.events.PacketEvent;
import com.comphenix.protocol.reflect.StructureModifier;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

/** 只有确认 ProtocolLib 存在后才会由反射加载的实现。 */
public final class ProtocolLibAccess implements ProtocolAccess {
  private JavaPlugin plugin;
  private boolean available;

  @Override
  public void initialize(JavaPlugin plugin, Settings settings, LoginSessions sessions) {
    this.plugin = plugin;
    ProtocolLibrary.getProtocolManager()
        .addPacketListener(new ProtocolLibPacketListener(plugin, sessions));
    available = true;
  }

  @Override
  public boolean isAvailable() {
    return available;
  }

  @Override
  public void sendBlankInventory(Player player, Settings settings, Logger logger) {
    if (!available || !settings.isEmptyBackpack()) return;
    try {
      ProtocolManager protocolManager = ProtocolLibrary.getProtocolManager();
      PacketContainer packet = protocolManager.createPacket(PacketType.Play.Server.WINDOW_ITEMS);
      packet.getIntegers().write(0, 0);
      ItemStack[] blankInventory = new ItemStack[45];
      Arrays.fill(blankInventory, new ItemStack(Material.AIR));
      StructureModifier<ItemStack[]> itemArrayModifier = packet.getItemArrayModifier();
      if (itemArrayModifier.size() > 0) {
        itemArrayModifier.write(0, blankInventory);
      } else {
        StructureModifier<List<ItemStack>> itemListModifier = packet.getItemListModifier();
        itemListModifier.write(0, Arrays.asList(blankInventory));
      }
      protocolManager.sendServerPacket(player, packet, false);
    } catch (Exception e) {
      logger.warning("发送空背包包失败: " + e.getMessage());
    }
  }

  @Override
  public void disable() {
    if (!available || plugin == null) return;
    try {
      ProtocolLibrary.getProtocolManager().removePacketListeners(plugin);
    } catch (Exception e) {
      plugin.getLogger().warning("移除 ProtocolLib 监听器失败: " + e.getMessage());
    }
    available = false;
  }
}

/** 未登录玩家的背包窗口包拦截。 */
final class ProtocolLibPacketListener extends PacketAdapter {
  private final LoginSessions sessions;

  ProtocolLibPacketListener(Plugin plugin, LoginSessions sessions) {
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
