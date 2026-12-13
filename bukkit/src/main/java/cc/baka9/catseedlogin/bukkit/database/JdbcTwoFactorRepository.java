package cc.baka9.catseedlogin.bukkit.database;

import cc.baka9.catseedlogin.common.model.TotpRecoveryCode;
import cc.baka9.catseedlogin.common.repository.RepositoryException;
import cc.baka9.catseedlogin.common.repository.TwoFactorRepository;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** 两步验证数据的 JDBC 实现。 */
public final class JdbcTwoFactorRepository implements TwoFactorRepository {
  private final ConnectionProvider connectionProvider;

  public JdbcTwoFactorRepository(ConnectionProvider connectionProvider) {
    this.connectionProvider = connectionProvider;
  }

  @Override
  public void updateSecret(String name, String secret) {
    synchronized (connectionProvider) {
      execute("UPDATE accounts SET totp_secret = ? WHERE name = ?", secret, name);
    }
  }

  @Override
  public void updateEnabled(String name, boolean enabled) {
    synchronized (connectionProvider) {
      execute("UPDATE accounts SET totp_enabled = ? WHERE name = ?", enabled ? "1" : "0", name);
    }
  }

  @Override
  public void saveRecoveryCodes(String name, List<TotpRecoveryCode> codes) {
    synchronized (connectionProvider) {
      execute("DELETE FROM totp_recovery_codes WHERE name = ?", name);
      for (TotpRecoveryCode code : codes) {
        execute(
            "INSERT INTO totp_recovery_codes (name, code_hash, used_at) VALUES (?,?,?)",
            code.getName(),
            code.getCodeHash(),
            null);
      }
    }
  }

  @Override
  public List<TotpRecoveryCode> findRecoveryCodes(String name) {
    synchronized (connectionProvider) {
      List<TotpRecoveryCode> codes = new ArrayList<>();
      try (PreparedStatement statement =
          connectionProvider
              .get()
              .prepareStatement("SELECT * FROM totp_recovery_codes WHERE name = ?")) {
        statement.setString(1, name);
        try (ResultSet resultSet = statement.executeQuery()) {
          while (resultSet.next()) {
            java.sql.Timestamp usedAt = resultSet.getTimestamp("used_at");
            codes.add(
                new TotpRecoveryCode(
                    resultSet.getString("name"),
                    resultSet.getString("code_hash"),
                    usedAt == null ? null : usedAt.getTime()));
          }
        }
        return codes;
      } catch (SQLException e) {
        throw new RepositoryException("查询恢复码失败: " + name, e);
      }
    }
  }

  @Override
  public TotpRecoveryCode findUnusedRecoveryCode(String name, String rawCode) {
    for (TotpRecoveryCode code : findRecoveryCodes(name)) {
      if (!code.isUsed() && code.matches(name, rawCode, code.getCodeHash())) {
        return code;
      }
    }
    return null;
  }

  @Override
  public void markRecoveryCodeUsed(String name, String codeHash) {
    synchronized (connectionProvider) {
      try (PreparedStatement statement =
          connectionProvider
              .get()
              .prepareStatement(
                  "UPDATE totp_recovery_codes SET used_at = ? WHERE name = ? AND code_hash = ? AND"
                      + " used_at IS NULL")) {
        statement.setTimestamp(1, new java.sql.Timestamp(System.currentTimeMillis()));
        statement.setString(2, name);
        statement.setString(3, codeHash);
        statement.executeUpdate();
      } catch (SQLException e) {
        throw new RepositoryException("标记恢复码已用失败: " + name, e);
      }
    }
  }

  @Override
  public void invalidateRecoveryCodes(String name) {
    synchronized (connectionProvider) {
      execute(
          "UPDATE totp_recovery_codes SET used_at = ? WHERE name = ? AND used_at IS NULL",
          new java.sql.Timestamp(System.currentTimeMillis()),
          name);
    }
  }

  private void execute(String sql, Object... values) {
    try (PreparedStatement statement = connectionProvider.get().prepareStatement(sql)) {
      for (int i = 0; i < values.length; i++) {
        statement.setObject(i + 1, values[i]);
      }
      statement.executeUpdate();
    } catch (SQLException e) {
      throw new RepositoryException("执行两步验证 SQL 失败", e);
    }
  }
}
