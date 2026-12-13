package cc.baka9.catseedlogin.bukkit.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.logging.Logger;

/** 复用单个连接并在连接失效时自动重连的模板。 */
public abstract class AbstractDatabase implements DatabaseConnection {
  protected final Logger logger;
  private Connection connection;

  protected AbstractDatabase(Logger logger) {
    this.logger = logger;
  }

  /** 打开一个全新的连接。 */
  protected abstract Connection openConnection() throws SQLException;

  @Override
  public synchronized Connection connection() throws SQLException {
    if (isValid()) {
      return connection;
    }
    close();
    connection = openConnection();
    return connection;
  }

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
  public synchronized void close() {
    if (connection == null) {
      return;
    }
    try {
      if (!connection.isClosed()) {
        connection.close();
      }
    } catch (SQLException e) {
      logger.warning("关闭数据库连接时出错: " + e.getMessage());
    } finally {
      connection = null;
    }
  }
}
