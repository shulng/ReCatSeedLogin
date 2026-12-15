package cc.baka9.catseedlogin.bukkit.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.logging.Logger;

/**
 * 复用单个连接并在连接失效时自动重连的模板。
 *
 * <p>连接访问由 {@link DatabaseManager} 的连接锁串行化，这里不再自行加锁。连接为 null、
 * 已关闭或 SELECT 1 探活失败时重开；回调抛出 SQLException 时由 DatabaseManager 调用 close() 使其失效。
 */
public abstract class AbstractDatabase implements DatabaseConnection {
  protected final Logger logger;
  private Connection connection;

  protected AbstractDatabase(Logger logger) {
    this.logger = logger;
  }

  /** 打开一个全新的连接。 */
  protected abstract Connection openConnection() throws SQLException;

  @Override
  public Connection connection() throws SQLException {
    if (isValid()) {
      return connection;
    }
    close();
    connection = openConnection();
    return connection;
  }

  /** 旧连接可能已被数据库端静默关闭（isClosed 仍为 false），用 SELECT 1 探活。 */
  private boolean isValid() throws SQLException {
    if (connection == null || connection.isClosed()) {
      return false;
    }
    try (PreparedStatement statement = connection.prepareStatement("SELECT 1")) {
      statement.executeQuery();
      return true;
    } catch (SQLException e) {
      return false;
    }
  }

  @Override
  public void close() {
    Connection current = connection;
    connection = null;
    if (current == null) {
      return;
    }
    try {
      if (!current.isClosed()) {
        current.close();
      }
    } catch (SQLException e) {
      logger.warning("关闭数据库连接时出错: " + e.getMessage());
    }
  }
}
