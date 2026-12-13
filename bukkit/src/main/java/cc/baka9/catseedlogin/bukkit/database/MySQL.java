package cc.baka9.catseedlogin.bukkit.database;

import cc.baka9.catseedlogin.bukkit.config.DatabaseConfig;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.logging.Logger;

public final class MySQL extends AbstractDatabase {
  private final DatabaseConfig config;

  public MySQL(Logger logger, DatabaseConfig config) {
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
