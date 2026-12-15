package cc.baka9.catseedlogin.bukkit.database;

import java.sql.Connection;
import java.sql.SQLException;

/**
 * 在 DatabaseManager 的连接锁内执行的数据库操作。
 *
 * <p>回调执行期间 reload/close 无法插入。回调抛出 SQLException 时当前连接会被关闭失效，下一次调用将重新建立连接。
 */
@FunctionalInterface
public interface ConnectionWork<T> {
  T execute(Connection connection) throws SQLException;
}
