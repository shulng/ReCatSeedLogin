package cc.baka9.catseedlogin.bukkit.database;

import cc.baka9.catseedlogin.common.model.LoginPlayer;
import cc.baka9.catseedlogin.common.repository.AccountRepository;
import cc.baka9.catseedlogin.common.repository.RepositoryException;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/** 账号表的 JDBC 实现。 */
public final class JdbcAccountRepository implements AccountRepository {
  private final ConnectionProvider connectionProvider;

  public JdbcAccountRepository(ConnectionProvider connectionProvider) {
    this.connectionProvider = connectionProvider;
  }

  @Override
  public void add(LoginPlayer player) {
    synchronized (connectionProvider) {
      String sql =
          "INSERT INTO accounts (name, password, lastAction, email, ips, location) VALUES"
              + " (?,?,?,?,?,?)";
      execute(
          sql,
          player.getName(),
          player.getPassword(),
          new Date(),
          player.getEmail(),
          player.getIps(),
          player.getLocation());
    }
  }

  @Override
  public void delete(String name) {
    synchronized (connectionProvider) {
      execute("DELETE FROM accounts WHERE name = ?", name);
    }
  }

  @Override
  public void update(LoginPlayer player) {
    synchronized (connectionProvider) {
      execute(
          "UPDATE accounts SET password = ?, lastAction = ?, email = ?, ips = ?, location = ? WHERE"
              + " name = ?",
          player.getPassword(),
          new Date(),
          player.getEmail(),
          player.getIps(),
          player.getLocation(),
          player.getName());
    }
  }

  @Override
  public LoginPlayer find(String name) {
    synchronized (connectionProvider) {
      try (PreparedStatement statement =
          connectionProvider.get().prepareStatement("SELECT * FROM accounts WHERE name = ?")) {
        statement.setString(1, name);
        try (ResultSet resultSet = statement.executeQuery()) {
          return resultSet.next() ? map(resultSet) : null;
        }
      } catch (SQLException e) {
        throw new RepositoryException("查询账号失败: " + name, e);
      }
    }
  }

  @Override
  public List<LoginPlayer> findAll() {
    synchronized (connectionProvider) {
      List<LoginPlayer> players = new ArrayList<>();
      try (PreparedStatement statement =
              connectionProvider.get().prepareStatement("SELECT * FROM accounts");
          ResultSet resultSet = statement.executeQuery()) {
        while (resultSet.next()) {
          players.add(map(resultSet));
        }
        return players;
      } catch (SQLException e) {
        throw new RepositoryException("查询全部账号失败", e);
      }
    }
  }

  @Override
  public List<LoginPlayer> findByIp(String ip) {
    synchronized (connectionProvider) {
      List<LoginPlayer> players = new ArrayList<>();
      try (PreparedStatement statement =
          connectionProvider.get().prepareStatement("SELECT * FROM accounts WHERE ips LIKE ?")) {
        statement.setString(1, "%" + ip + "%");
        try (ResultSet resultSet = statement.executeQuery()) {
          while (resultSet.next()) {
            players.add(map(resultSet));
          }
        }
        return players;
      } catch (SQLException e) {
        throw new RepositoryException("按 IP 查询账号失败: " + ip, e);
      }
    }
  }

  private void execute(String sql, Object... values) {
    try (PreparedStatement statement = connectionProvider.get().prepareStatement(sql)) {
      for (int i = 0; i < values.length; i++) {
        statement.setObject(i + 1, values[i]);
      }
      statement.executeUpdate();
    } catch (SQLException e) {
      throw new RepositoryException("执行账号 SQL 失败", e);
    }
  }

  private static LoginPlayer map(ResultSet resultSet) throws SQLException {
    LoginPlayer player =
        new LoginPlayer(resultSet.getString("name"), resultSet.getString("password"));
    player.setLastAction(
        resultSet.getTimestamp("lastAction") == null
            ? 0
            : resultSet.getTimestamp("lastAction").getTime());
    player.setEmail(resultSet.getString("email"));
    player.setIps(resultSet.getString("ips"));
    player.setLocation(resultSet.getString("location"));
    try {
      player.setTotpSecret(resultSet.getString("totp_secret"));
      player.setTotpEnabled("1".equals(resultSet.getString("totp_enabled")));
    } catch (SQLException ignored) {
      // 旧库尚未迁移时忽略缺失列
    }
    return player;
  }
}
