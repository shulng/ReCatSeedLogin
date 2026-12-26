package cc.baka9.catseedlogin.bukkit.database;

import cc.baka9.catseedlogin.bukkit.config.DatabaseConfig;
import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.logging.Logger;

/** 数据库连接提供者。实现负责连接复用与失效重连。 */
public interface DatabaseConnection extends AutoCloseable {
  Connection connection() throws SQLException;

  @Override
  void close();
}

@FunctionalInterface
interface ConnectionProvider {
  Connection get() throws SQLException;
}

/** 复用单个连接并在连接失效时自动重连的模板。 */
abstract class AbstractDatabase implements DatabaseConnection {
  protected final Logger logger;
  private Connection connection;

  AbstractDatabase(Logger logger) {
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

final class MySQL extends AbstractDatabase {
  private final DatabaseConfig config;

  MySQL(Logger logger, DatabaseConfig config) {
    super(logger);
    this.config = config;
  }

  @Override
  protected Connection openConnection() throws SQLException {
    try {
      Class.forName("com.mysql.cj.jdbc.Driver");
      return DriverManager.getConnection(
          "jdbc:mysql://"
              + config.host()
              + ":"
              + config.port()
              + "/"
              + config.database()
              + "?characterEncoding=UTF-8",
          config.user(),
          config.password());
    } catch (ClassNotFoundException e) {
      throw new SQLException(e);
    }
  }
}

final class SQLite extends AbstractDatabase {
  private final File dataFolder;

  SQLite(Logger logger, File dataFolder) {
    super(logger);
    this.dataFolder = dataFolder;
  }

  @Override
  protected Connection openConnection() throws SQLException {
    try {
      if (!dataFolder.exists() && !dataFolder.mkdirs()) {
        logger.warning("无法创建插件数据目录: " + dataFolder.getAbsolutePath());
      }
      Class.forName("org.sqlite.JDBC");
      return DriverManager.getConnection(
          "jdbc:sqlite:" + new File(dataFolder, "accounts.db").getAbsolutePath());
    } catch (ClassNotFoundException e) {
      throw new SQLException(e);
    }
  }
}
