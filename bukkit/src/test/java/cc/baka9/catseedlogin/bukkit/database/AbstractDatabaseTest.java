package cc.baka9.catseedlogin.bukkit.database;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

/** AbstractDatabase 的连接复用、关闭与异常后重开语义。 */
class AbstractDatabaseTest {
  private static final Logger LOGGER = Logger.getLogger(AbstractDatabaseTest.class.getName());

  private static final class StubDatabase extends AbstractDatabase {
    private int opened;

    StubDatabase() {
      super(LOGGER);
    }

    @Override
    protected Connection openConnection() {
      opened++;
      return FakeJdbcConnections.connection("stub-" + opened);
    }
  }

  @Test
  void connectionIsReusedUntilClosed() throws Exception {
    StubDatabase database = new StubDatabase();
    Connection first = database.connection();

    assertSame(first, database.connection());
    assertEquals(1, database.opened);

    database.close();
    Connection second = database.connection();
    assertNotSame(first, second);
    assertEquals(2, database.opened);
  }

  @Test
  void staleConnectionIsReopenedByProbe() throws Exception {
    final AtomicBoolean failProbe = new AtomicBoolean(false);
    final int[] opened = {0};
    AbstractDatabase database =
        new AbstractDatabase(LOGGER) {
          @Override
          protected Connection openConnection() {
            opened[0]++;
            final Connection delegate = FakeJdbcConnections.connection("stale-" + opened[0]);
            return (Connection)
                Proxy.newProxyInstance(
                    Connection.class.getClassLoader(),
                    new Class<?>[] {Connection.class},
                    (proxy, method, args) -> {
                      if ("prepareStatement".equals(method.getName()) && failProbe.get()) {
                        throw new SQLException("stale");
                      }
                      try {
                        return method.invoke(delegate, args);
                      } catch (InvocationTargetException e) {
                        throw e.getCause();
                      }
                    });
          }
        };

    Connection first = database.connection();
    failProbe.set(true);
    Connection second = database.connection();

    assertNotSame(first, second);
    assertEquals(2, opened[0]);
  }

  @Test
  void sqlExceptionFromCallbackClosesAndReopens() throws Exception {
    StubDatabase database = new StubDatabase();
    DatabaseManager manager = new DatabaseManager(LOGGER, settings -> database, null);
    Connection first = manager.withConnection(connection -> connection);

    assertThrows(
        SQLException.class,
        () ->
            manager.withConnection(
                connection -> {
                  throw new SQLException("boom");
                }));

    Connection second = manager.withConnection(connection -> connection);
    assertNotSame(first, second);
    assertEquals(2, database.opened);
  }
}
