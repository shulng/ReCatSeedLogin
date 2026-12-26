package cc.baka9.catseedlogin.bukkit.database;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.logging.Logger;

public final class SQLite extends AbstractDatabase {
  private final File dataFolder;

  public SQLite(Logger logger, File dataFolder) {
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
