package cc.baka9.catseedlogin.bukkit.protocol;

import cc.baka9.catseedlogin.bukkit.config.Settings;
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

/** ProtocolLib 的隔离边界：未安装或未启用时所有调用安全降级。 */
public final class ProtocolBridge {
  private final JavaPlugin plugin;
  private final Settings settings;
  private final LoginSessions sessions;
  private final Logger logger;
  private boolean available;

  public ProtocolBridge(JavaPlugin plugin, Settings settings, LoginSessions sessions) {
    this.plugin = plugin;
    this.settings = settings;
    this.sessions = sessions;
    this.logger = plugin.getLogger();
  }

  /** 尝试加载 ProtocolLib 并注册监听器；失败时只记录日志。 */
  public void initialize() {
    if (!settings.isEmptyBackpack()) return;
    try {
      Class.forName("com.comphenix.protocol.ProtocolLibrary");
      ProtocolLibrary.getProtocolManager()
          .addPacketListener(new ProtocolLibPacketListener(plugin, sessions));
      available = true;
    } catch (ClassNotFoundException | LinkageError e) {
      logger.warning("未找到 ProtocolLib，空背包功能不可用");
    }
  }

  public boolean isAvailable() {
    return available;
  }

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

  public void disable() {
    if (!available) return;
    try {
      ProtocolLibrary.getProtocolManager().removePacketListeners(plugin);
    } catch (Exception e) {
      logger.warning("移除 ProtocolLib 监听器失败: " + e.getMessage());
    }
    available = false;
  }
}
