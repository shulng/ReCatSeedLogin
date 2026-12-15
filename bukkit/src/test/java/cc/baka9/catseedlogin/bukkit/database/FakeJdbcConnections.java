package cc.baka9.catseedlogin.bukkit.database;

import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

/** 测试用的最小 JDBC 连接替身，覆盖 SchemaInitializer 会调用的入口。 */
final class FakeJdbcConnections {
  private FakeJdbcConnections() {}

  static Connection connection(String label) {
    return (Connection)
        Proxy.newProxyInstance(
            Connection.class.getClassLoader(),
            new Class<?>[] {Connection.class},
            (proxy, method, args) -> {
              String name = method.getName();
              if ("toString".equals(name)) {
                return "FakeConnection[" + label + "]";
              }
              if ("hashCode".equals(name)) {
                return System.identityHashCode(proxy);
              }
              if ("equals".equals(name)) {
                return proxy == args[0];
              }
              if ("isClosed".equals(name)) {
                return false;
              }
              if ("prepareStatement".equals(name)) {
                return preparedStatement();
              }
              if ("getMetaData".equals(name)) {
                return databaseMetaData();
              }
              return defaultValue(method.getReturnType());
            });
  }

  private static PreparedStatement preparedStatement() {
    return (PreparedStatement)
        Proxy.newProxyInstance(
            PreparedStatement.class.getClassLoader(),
            new Class<?>[] {PreparedStatement.class},
            (proxy, method, args) -> {
              String name = method.getName();
              if ("executeQuery".equals(name) || "getResultSet".equals(name)) {
                return resultSet();
              }
              if ("toString".equals(name)) {
                return "FakePreparedStatement";
              }
              if ("hashCode".equals(name)) {
                return System.identityHashCode(proxy);
              }
              if ("equals".equals(name)) {
                return proxy == args[0];
              }
              return defaultValue(method.getReturnType());
            });
  }

  private static DatabaseMetaData databaseMetaData() {
    return (DatabaseMetaData)
        Proxy.newProxyInstance(
            DatabaseMetaData.class.getClassLoader(),
            new Class<?>[] {DatabaseMetaData.class},
            (proxy, method, args) -> {
              String name = method.getName();
              if ("getColumns".equals(name)) {
                return resultSet();
              }
              if ("toString".equals(name)) {
                return "FakeDatabaseMetaData";
              }
              if ("hashCode".equals(name)) {
                return System.identityHashCode(proxy);
              }
              if ("equals".equals(name)) {
                return proxy == args[0];
              }
              return defaultValue(method.getReturnType());
            });
  }

  private static ResultSet resultSet() {
    return (ResultSet)
        Proxy.newProxyInstance(
            ResultSet.class.getClassLoader(),
            new Class<?>[] {ResultSet.class},
            (proxy, method, args) -> {
              String name = method.getName();
              if ("next".equals(name)) {
                return false;
              }
              if ("isClosed".equals(name)) {
                return false;
              }
              if ("toString".equals(name)) {
                return "FakeResultSet";
              }
              if ("hashCode".equals(name)) {
                return System.identityHashCode(proxy);
              }
              if ("equals".equals(name)) {
                return proxy == args[0];
              }
              return defaultValue(method.getReturnType());
            });
  }

  private static Object defaultValue(Class<?> type) {
    if (!type.isPrimitive()) {
      return null;
    }
    if (type == boolean.class) {
      return false;
    }
    if (type == char.class) {
      return '\0';
    }
    if (type == byte.class) {
      return (byte) 0;
    }
    if (type == short.class) {
      return (short) 0;
    }
    if (type == int.class) {
      return 0;
    }
    if (type == long.class) {
      return 0L;
    }
    if (type == float.class) {
      return 0F;
    }
    if (type == double.class) {
      return 0D;
    }
    return null;
  }
}
