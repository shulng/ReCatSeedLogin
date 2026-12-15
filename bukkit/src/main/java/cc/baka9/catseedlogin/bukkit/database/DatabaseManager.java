package cc.baka9.catseedlogin.bukkit.database;

import cc.baka9.catseedlogin.bukkit.config.DatabaseSettings;
import cc.baka9.catseedlogin.common.repository.AccountRepository;
import cc.baka9.catseedlogin.common.repository.LocationRepository;
import cc.baka9.catseedlogin.common.repository.TwoFactorRepository;
import java.sql.SQLException;
import java.util.logging.Logger;
import org.bukkit.plugin.java.JavaPlugin;

/** 数据库生命周期与仓储装配。上层只依赖仓储接口。 */
public final class DatabaseManager implements ConnectionExecutor, AutoCloseable {
  private final Logger logger;
  private final DatabaseConnectionFactory connectionFactory;
  private final JdbcAccountRepository accounts;
  private final JdbcLocationRepository locations;
  private final JdbcTwoFactorRepository twoFactor;
  private volatile DatabaseConnection connection;

  public DatabaseManager(JavaPlugin plugin, DatabaseSettings settings) throws SQLException {
    this(plugin.getLogger(), configuredFactory(plugin, plugin.getLogger()), settings);
  }

  /** 测试用：注入连接工厂，跳过 Bukkit 插件与配置读取。 */
  DatabaseManager(Logger logger, DatabaseConnectionFactory factory, DatabaseSettings settings)
      throws SQLException {
    this.logger = logger;
    this.connectionFactory = factory;
    this.accounts = new JdbcAccountRepository(this);
    this.locations = new JdbcLocationRepository(this);
    this.twoFactor = new JdbcTwoFactorRepository(this);
    connect(settings);
  }

  private static DatabaseConnectionFactory configuredFactory(JavaPlugin plugin, Logger logger) {
    return settings ->
        settings.isMySql()
            ? new MySQL(logger, settings.getDatabaseConfig())
            : new SQLite(logger, plugin.getDataFolder());
  }

  private synchronized void connect(DatabaseSettings settings) throws SQLException {
    close();
    connection = connectionFactory.open(settings);
    try {
      new SchemaInitializer(logger, this).initialize();
    } catch (SQLException e) {
      close();
      throw e;
    }
  }

  /** 配置重载后重建连接并校验表结构。 */
  public synchronized void reload(DatabaseSettings settings) throws SQLException {
    connect(settings);
  }

  /**
   * 在 DatabaseManager 的连接锁内执行数据库操作。
   *
   * <p>锁内完成 null 检查与 connection() 调用，reload/close 无法插入。回调抛出 SQLException
   * 时当前连接会被关闭失效，下一次调用将重新建立连接。
   */
  @Override
  public synchronized <T> T withConnection(ConnectionWork<T> work) throws SQLException {
    DatabaseConnection current = connection;
    if (current == null) {
      throw new SQLException("数据库连接已关闭");
    }
    try {
      return work.execute(current.connection());
    } catch (SQLException | RuntimeException e) {
      current.close();
      throw e;
    }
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
    DatabaseConnection current = connection;
    connection = null;
    if (current != null) {
      current.close();
    }
  }
}
