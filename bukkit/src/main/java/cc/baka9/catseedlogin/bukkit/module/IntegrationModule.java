package cc.baka9.catseedlogin.bukkit.module;

import cc.baka9.catseedlogin.bukkit.protocol.ProtocolBridge;
import cc.baka9.catseedlogin.bukkit.util.TwoFactorMessageUtil;
import cc.baka9.catseedlogin.common.util.SecretCodec;
import java.util.logging.Logger;
import org.bukkit.plugin.java.JavaPlugin;

/** 可选集成（ProtocolLib、adventure、密钥文件）。 */
public final class IntegrationModule implements BukkitModule {
  private static final String LEGACY_BLINDING_PLUGIN = "CatSeedLoginBlinding";

  private final JavaPlugin plugin;
  private final ProtocolBridge protocol;

  public IntegrationModule(JavaPlugin plugin, ProtocolBridge protocol) {
    this.plugin = plugin;
    this.protocol = protocol;
  }

  @Override
  public void enable() {
    Logger logger = plugin.getLogger();
    TwoFactorMessageUtil.probe();
    try {
      SecretCodec.init(plugin.getDataFolder());
    } catch (Exception error) {
      logger.warning("初始化两步验证密钥文件失败，两步验证将不可用: " + error.getMessage());
    }
    if (plugin.getServer().getPluginManager().getPlugin(LEGACY_BLINDING_PLUGIN) != null) {
      logger.warning("检测到 " + LEGACY_BLINDING_PLUGIN + " 插件，与内置的登录前失明功能冲突！");
      logger.warning(
          "请删除 " + LEGACY_BLINDING_PLUGIN + " 插件，改用 settings.before-login.blinding 控制该功能");
    }
    protocol.initialize();
  }

  @Override
  public void disable() {
    protocol.disable();
  }
}
