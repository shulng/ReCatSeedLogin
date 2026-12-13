package cc.baka9.catseedlogin.bukkit.config;

/** 数据库连接配置快照。 */
public final class DatabaseConfig {
  private final boolean mysql;
  private final String host;
  private final int port;
  private final String database;
  private final String user;
  private final String password;

  public DatabaseConfig(
      boolean mysql, String host, int port, String database, String user, String password) {
    this.mysql = mysql;
    this.host = host;
    this.port = port;
    this.database = database;
    this.user = user;
    this.password = password;
  }

  public boolean mysql() {
    return mysql;
  }

  public String host() {
    return host;
  }

  public int port() {
    return port;
  }

  public String database() {
    return database;
  }

  public String user() {
    return user;
  }

  public String password() {
    return password;
  }
}
