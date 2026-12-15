package cc.baka9.catseedlogin.bukkit.database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.logging.Logger;

/** 只负责建表与列迁移，与业务查询分离。 */
public final class SchemaInitializer {
  private final Logger logger;
  private final ConnectionExecutor connectionExecutor;

  public SchemaInitializer(Logger logger, ConnectionExecutor connectionExecutor) {
    this.logger = logger;
    this.connectionExecutor = connectionExecutor;
  }

  public void initialize() throws SQLException {
    connectionExecutor.withConnection(
        connection -> {
          execute(
              connection,
              "CREATE TABLE IF NOT EXISTS accounts (name CHAR(255), password CHAR(255), email"
                  + " CHAR(255), ips CHAR(255), lastAction TIMESTAMP, location CHAR(255)"
                  + " DEFAULT NULL)");
          addColumnIfMissing(connection, "email");
          addColumnIfMissing(connection, "ips");
          addColumnIfMissing(connection, "location");
          addColumnIfMissing(connection, "totp_secret");
          addColumnIfMissing(connection, "totp_enabled");
          try {
            execute(
                connection,
                "CREATE TABLE IF NOT EXISTS totp_recovery_codes (name CHAR(255), code_hash"
                    + " CHAR(255), used_at TIMESTAMP NULL)");
          } catch (SQLException e) {
            logger.severe("Failed to create totp_recovery_codes table: " + e.getMessage());
          }
          return null;
        });
  }

  private void execute(Connection connection, String sql) throws SQLException {
    try (PreparedStatement statement = connection.prepareStatement(sql)) {
      statement.executeUpdate();
    }
  }

  private void addColumnIfMissing(Connection connection, String columnName) {
    if (columnExists(connection, "accounts", columnName)) {
      return;
    }
    try {
      execute(connection, "ALTER TABLE accounts ADD " + columnName + " CHAR(255)");
    } catch (SQLException e) {
      logger.warning("Failed to add column " + columnName + ": " + e.getMessage());
    }
  }

  private boolean columnExists(Connection connection, String tableName, String columnName) {
    try (ResultSet resultSet =
        connection.getMetaData().getColumns(null, null, tableName, columnName)) {
      return resultSet.next();
    } catch (SQLException e) {
      return false;
    }
  }
}
