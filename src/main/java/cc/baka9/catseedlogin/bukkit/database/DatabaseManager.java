package cc.baka9.catseedlogin.bukkit.database;

import cc.baka9.catseedlogin.bukkit.config.Settings;
import cc.baka9.catseedlogin.common.repository.AccountRepository;
import cc.baka9.catseedlogin.common.repository.LocationRepository;
import cc.baka9.catseedlogin.common.repository.TwoFactorRepository;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.logging.Logger;
import org.bukkit.plugin.java.JavaPlugin;

/** 数据库生命周期与仓储装配。上层只依赖仓储接口。 */
public final class DatabaseManager implements ConnectionProvider, AutoCloseable {
  private final JavaPlugin plugin;
  private final Logger logger;
  private final JdbcAccountRepository accounts;
  private final JdbcLocationRepository locations;
  private final JdbcTwoFactorRepository twoFactor;
  private volatile DatabaseConnection connection;

  public DatabaseManager(JavaPlugin plugin, Settings settings) throws SQLException {
    this.plugin = plugin;
    this.logger = plugin.getLogger();
    this.accounts = new JdbcAccountRepository(this);
    this.locations = new JdbcLocationRepository(this);
    this.twoFactor = new JdbcTwoFactorRepository(this);
    connect(settings);
  }

  private synchronized void connect(Settings settings) throws SQLException {
    close();
    connection =
        settings.isMySql()
            ? new MySQL(logger, settings.getDatabaseConfig())
            : new SQLite(logger, plugin.getDataFolder());
    try {
      new SchemaInitializer(logger, this).initialize();
    } catch (SQLException e) {
      close();
      throw e;
    }
  }

  /** 配置重载后重建连接并校验表结构。 */
  public synchronized void reload(Settings settings) throws SQLException {
    connect(settings);
  }

  @Override
  public Connection get() throws SQLException {
    DatabaseConnection current = connection;
    if (current == null) {
      throw new SQLException("数据库连接已关闭");
    }
    return current.connection();
  }

  public AccountRepository accounts() {
    return accounts;
  }

  public LocationRepository locations() {
    return locations;
  }

  public TwoFactorRepository twoFactor() {
    return twoFactor;
  }

  @Override
  public synchronized void close() {
    if (connection != null) {
      connection.close();
      connection = null;
    }
  }
}

/** 只负责建表与列迁移，与业务查询分离。 */
final class SchemaInitializer {
  private final Logger logger;
  private final ConnectionProvider connectionProvider;

  SchemaInitializer(Logger logger, ConnectionProvider connectionProvider) {
    this.logger = logger;
    this.connectionProvider = connectionProvider;
  }

  void initialize() throws SQLException {
    execute(
        "CREATE TABLE IF NOT EXISTS accounts (name CHAR(255), password CHAR(255), email CHAR(255),"
            + " ips CHAR(255), lastAction TIMESTAMP, location CHAR(255) DEFAULT NULL)");
    addColumnIfMissing("email");
    addColumnIfMissing("ips");
    addColumnIfMissing("location");
    addColumnIfMissing("totp_secret");
    addColumnIfMissing("totp_enabled");
    try {
      execute(
          "CREATE TABLE IF NOT EXISTS totp_recovery_codes (name CHAR(255), code_hash CHAR(255),"
              + " used_at TIMESTAMP NULL)");
    } catch (SQLException e) {
      logger.severe("Failed to create totp_recovery_codes table: " + e.getMessage());
    }
  }

  private void execute(String sql) throws SQLException {
    try (PreparedStatement statement = connectionProvider.get().prepareStatement(sql)) {
      statement.executeUpdate();
    }
  }

  private void addColumnIfMissing(String columnName) {
    if (columnExists("accounts", columnName)) {
      return;
    }
    try {
      execute("ALTER TABLE accounts ADD " + columnName + " CHAR(255)");
    } catch (SQLException e) {
      logger.warning("Failed to add column " + columnName + ": " + e.getMessage());
    }
  }

  private boolean columnExists(String tableName, String columnName) {
    try (ResultSet resultSet =
        connectionProvider.get().getMetaData().getColumns(null, null, tableName, columnName)) {
      return resultSet.next();
    } catch (SQLException e) {
      return false;
    }
  }
}
