package cc.baka9.catseedlogin.bukkit.protocol;

import cc.baka9.catseedlogin.bukkit.config.LoginPolicySettings;
import cc.baka9.catseedlogin.bukkit.player.LoginSessions;
import java.util.logging.Logger;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

/** ProtocolLib 的隔离边界：未安装或未启用时所有调用安全降级。 */
public final class ProtocolBridge {
  private final JavaPlugin plugin;
  private final LoginPolicySettings settings;
  private final LoginSessions sessions;
  private final Logger logger;
  private ProtocolAccess access;

  public ProtocolBridge(JavaPlugin plugin, LoginPolicySettings settings, LoginSessions sessions) {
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
      Class<?> accessType =
          Class.forName("cc.baka9.catseedlogin.bukkit.protocol.ProtocolLibAccess");
      ProtocolAccess created =
          (ProtocolAccess)
              accessType
                  .getDeclaredConstructor(LoginPolicySettings.class, Logger.class)
                  .newInstance(settings, logger);
      created.initialize(plugin, sessions);
      access = created;
    } catch (ClassNotFoundException | LinkageError e) {
      logger.warning("未找到 ProtocolLib，空背包功能不可用");
    } catch (Exception e) {
      logger.warning("ProtocolLib 初始化失败，空背包功能不可用: " + e.getMessage());
    }
  }

  public boolean isAvailable() {
    return access != null && access.isAvailable();
  }

  public void sendBlankInventory(Player player) {
    if (access != null) access.sendBlankInventory(player);
  }

  public void disable() {
    if (access != null) {
      access.disable();
      access = null;
    }
  }
}
