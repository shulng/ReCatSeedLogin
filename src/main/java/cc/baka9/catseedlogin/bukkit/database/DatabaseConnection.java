package cc.baka9.catseedlogin.bukkit.database;

import java.sql.Connection;
import java.sql.SQLException;

/** 数据库连接提供者。实现负责连接复用与失效重连。 */
public interface DatabaseConnection extends AutoCloseable {
  Connection connection() throws SQLException;

  @Override
  void close();
}
