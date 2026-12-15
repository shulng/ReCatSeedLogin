package cc.baka9.catseedlogin.bukkit.database;

import cc.baka9.catseedlogin.bukkit.config.DatabaseSettings;
import java.sql.SQLException;

/** 按数据库配置创建底层连接实现。 */
@FunctionalInterface
interface DatabaseConnectionFactory {
  DatabaseConnection open(DatabaseSettings settings) throws SQLException;
}
