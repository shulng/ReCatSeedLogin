package cc.baka9.catseedlogin.bukkit.database;

import cc.baka9.catseedlogin.common.repository.LocationRepository;
import cc.baka9.catseedlogin.common.repository.RepositoryException;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/** 离线位置的 JDBC 实现。 */
public final class JdbcLocationRepository implements LocationRepository {
  private final ConnectionProvider connectionProvider;

  public JdbcLocationRepository(ConnectionProvider connectionProvider) {
    this.connectionProvider = connectionProvider;
  }

  @Override
  public void updateLocation(String name, String location) {
    synchronized (connectionProvider) {
      try (PreparedStatement statement =
          connectionProvider
              .get()
              .prepareStatement("UPDATE accounts SET location = ? WHERE name = ?")) {
        statement.setString(1, location);
        statement.setString(2, name);
        statement.executeUpdate();
      } catch (SQLException e) {
        throw new RepositoryException("更新离线位置失败: " + name, e);
      }
    }
  }

  @Override
  public String findLocation(String name) {
    synchronized (connectionProvider) {
      try (PreparedStatement statement =
          connectionProvider
              .get()
              .prepareStatement("SELECT location FROM accounts WHERE name = ?")) {
        statement.setString(1, name);
        try (ResultSet resultSet = statement.executeQuery()) {
          return resultSet.next() ? resultSet.getString("location") : null;
        }
      } catch (SQLException e) {
        throw new RepositoryException("读取离线位置失败: " + name, e);
      }
    }
  }
}
