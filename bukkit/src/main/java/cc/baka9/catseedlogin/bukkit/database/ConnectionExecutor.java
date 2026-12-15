package cc.baka9.catseedlogin.bukkit.database;

import java.sql.SQLException;

/** 在 DatabaseManager 连接锁内执行数据库操作的统一入口。 */
public interface ConnectionExecutor {
  <T> T withConnection(ConnectionWork<T> work) throws SQLException;
}
