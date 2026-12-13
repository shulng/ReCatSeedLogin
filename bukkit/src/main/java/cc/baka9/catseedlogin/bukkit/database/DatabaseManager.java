package cc.baka9.catseedlogin.bukkit.database;

import cc.baka9.catseedlogin.bukkit.config.Settings;
import cc.baka9.catseedlogin.common.repository.AccountRepository;
import cc.baka9.catseedlogin.common.repository.LocationRepository;
import cc.baka9.catseedlogin.common.repository.TwoFactorRepository;
import java.sql.Connection;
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
