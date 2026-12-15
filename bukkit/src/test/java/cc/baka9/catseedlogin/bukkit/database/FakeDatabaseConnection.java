package cc.baka9.catseedlogin.bukkit.database;

import java.sql.Connection;
import java.sql.SQLException;

/** 每次连接失效后重新开一个新 connection 的 DatabaseConnection 替身。 */
final class FakeDatabaseConnection implements DatabaseConnection {
  private final String label;
  private Connection current;
  private int opens;
  private int connectionCalls;
  private int closeCalls;

  FakeDatabaseConnection() {
    this("fake");
  }

  FakeDatabaseConnection(String label) {
    this.label = label;
  }

  @Override
  public Connection connection() throws SQLException {
    connectionCalls++;
    if (current == null) {
      opens++;
      current = FakeJdbcConnections.connection(label + "-" + opens);
    }
    return current;
  }

  @Override
  public void close() {
    closeCalls++;
    current = null;
  }

  int opens() {
    return opens;
  }

  int connectionCalls() {
    return connectionCalls;
  }

  int closeCalls() {
    return closeCalls;
  }
}
