package cc.baka9.catseedlogin.bukkit.database;

import java.sql.Connection;
import java.sql.SQLException;

@FunctionalInterface
public interface ConnectionProvider {
  Connection get() throws SQLException;
}
