package cc.baka9.catseedlogin.bukkit.protocol;

import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.reflect.StructureModifier;
import java.util.Arrays;
import java.util.List;
import java.util.logging.Logger;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/** 只有确认 ProtocolLib 存在后才会由反射加载的实现。 */
public final class ProtocolLibAccess implements ProtocolAccess {
  private final LoginPolicySettings settings;
  private final Logger logger;
  private PacketListenerRegistration<ProtocolLibPacketListener> listenerRegistration;
  private boolean available;

  public ProtocolLibAccess(LoginPolicySettings settings, Logger logger) {
    this.settings = settings;
    this.logger = logger;
  }

  @Override
  public void initialize(JavaPlugin plugin, LoginSessions sessions) {
    ProtocolManager protocolManager = ProtocolLibrary.getProtocolManager();
    listenerRegistration =
        new PacketListenerRegistration<>(
            listener -> protocolManager.addPacketListener(listener),
            listener -> protocolManager.removePacketListener(listener));
    listenerRegistration.register(new ProtocolLibPacketListener(plugin, sessions));
    available = true;
  }

  @Override
  public boolean isAvailable() {
    return available;
  }

  @Override
  public void sendBlankInventory(Player player) {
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
    if (!available || listenerRegistration == null) return;
    try {
      listenerRegistration.unregister();
    } catch (Exception e) {
      logger.warning("移除 ProtocolLib 监听器失败: " + e.getMessage());
    } finally {
      listenerRegistration = null;
      available = false;
    }
  }
}
