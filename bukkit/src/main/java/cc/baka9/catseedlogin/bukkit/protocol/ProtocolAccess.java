package cc.baka9.catseedlogin.bukkit.protocol;

import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** ProtocolLib 接入边界，避免主类加载时解析可选的 ProtocolLib 类。 */
public interface ProtocolAccess {

  void initialize(JavaPlugin plugin, LoginSessions sessions);

  boolean isAvailable();

  void sendBlankInventory(Player player);

  void disable();
}
