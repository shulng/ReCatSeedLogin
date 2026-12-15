package cc.baka9.catseedlogin.bukkit.application;

import cc.baka9.catseedlogin.common.i18n.MessageKey;
import cc.baka9.catseedlogin.common.i18n.MessageResolver;
import java.util.logging.Logger;

/** 管理 reload 子命令应用服务：配置、数据库、缓存与代理通信的重载编排。 */
public final class AdminReloadApplicationService {
  private final Port port;
  private final Logger logger;
  private final MessageResolver messageResolver;

  public AdminReloadApplicationService(Port port, Logger logger, MessageResolver messageResolver) {
    this.port = port;
    this.logger = logger;
    this.messageResolver = messageResolver;
  }

  /** reload 用例依赖的平台与领域能力端口。 */
  public interface Port {
    void reloadConfiguration();

    void reloadDatabase() throws Exception;

    void reloadCache() throws Exception;

    void stopCommunication() throws Exception;

    void startCommunication() throws Exception;

    boolean isProxyEnabled();
  }

  /** 执行 reload：先重载配置，再依次重建数据库、缓存与代理通信。 */
  public boolean reload(MessageSink sender) {
    port.reloadConfiguration();
    try {
      port.reloadDatabase();
      port.reloadCache();
    } catch (Exception e) {
      logger.warning("加载数据库时出错");
      e.printStackTrace();
    }
    try {
      // 同步关闭监听端口，确保紧接着的重新启动不会复用仍未释放的 ServerSocket。
      port.stopCommunication();
    } catch (Exception e) {
      logger.warning("停止通信服务时出错");
      e.printStackTrace();
    }
    if (port.isProxyEnabled()) {
      try {
        port.startCommunication();
      } catch (Exception e) {
        logger.warning("启动通信服务时出错");
        e.printStackTrace();
      }
    }
    sender.sendMessage(messageResolver.resolve(MessageKey.CONFIG_RELOADED_MSG));
    return true;
  }
}
