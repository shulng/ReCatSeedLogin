package cc.baka9.catseedlogin.bukkit.database;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;
import org.junit.jupiter.api.Test;

/** DatabaseManager 连接锁与连接失效语义的并发单测（无数据库，使用 fake）。 */
class DatabaseManagerConcurrencyTest {
  private static final Logger LOGGER =
      Logger.getLogger(DatabaseManagerConcurrencyTest.class.getName());

  private static DatabaseManager newManager(DatabaseConnectionFactory factory) throws SQLException {
    return new DatabaseManager(LOGGER, factory, null);
  }

  private static void awaitLatch(CountDownLatch latch) throws SQLException {
    try {
      if (!latch.await(5, TimeUnit.SECONDS)) {
        throw new SQLException("等待 latch 超时");
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new SQLException("等待 latch 被中断", e);
    }
  }

  @Test
  void withConnectionSerializesConcurrentCallbacks() throws Exception {
    FakeDatabaseConnection database = new FakeDatabaseConnection();
    DatabaseManager manager = newManager(settings -> database);

    CountDownLatch firstEntered = new CountDownLatch(1);
    CountDownLatch releaseFirst = new CountDownLatch(1);
    AtomicReference<Throwable> failure = new AtomicReference<>();

    Thread first =
        new Thread(
            () -> {
              try {
                manager.withConnection(
                    connection -> {
                      firstEntered.countDown();
                      awaitLatch(releaseFirst);
                      return null;
                    });
              } catch (Throwable t) {
                failure.set(t);
              }
            });
    first.start();
    assertTrue(firstEntered.await(5, TimeUnit.SECONDS), "第一个回调应进入");

    CountDownLatch secondAttempted = new CountDownLatch(1);
    CountDownLatch secondEntered = new CountDownLatch(1);
    Thread second =
        new Thread(
            () -> {
              secondAttempted.countDown();
              try {
                manager.withConnection(
                    connection -> {
                      secondEntered.countDown();
                      return null;
                    });
              } catch (Throwable t) {
                failure.set(t);
              }
            });
    second.start();
    assertTrue(secondAttempted.await(5, TimeUnit.SECONDS));
    assertFalse(
        secondEntered.await(200, TimeUnit.MILLISECONDS), "第二个 withConnection 不应同时进入回调");

    releaseFirst.countDown();
    first.join(5000);
    second.join(5000);
    assertTrue(secondEntered.await(5, TimeUnit.SECONDS));
    assertNull(failure.get());
  }

  @Test
  void withConnectionRunsInsideManagerLock() throws Exception {
    DatabaseManager manager = newManager(settings -> new FakeDatabaseConnection());
    boolean[] held = new boolean[1];

    manager.withConnection(
        connection -> {
          held[0] = Thread.holdsLock(manager);
          return null;
        });

    assertTrue(held[0], "withConnection 回调必须在 DatabaseManager 锁内执行");
  }

  @Test
  void withConnectionAfterCloseThrowsSQLException() throws Exception {
    FakeDatabaseConnection database = new FakeDatabaseConnection();
    DatabaseManager manager = newManager(settings -> database);
    manager.close();

    SQLException error =
        assertThrows(SQLException.class, () -> manager.withConnection(connection -> null));

    assertEquals("数据库连接已关闭", error.getMessage());
    assertEquals(1, database.closeCalls());
    assertThrows(SQLException.class, () -> manager.withConnection(connection -> null));
  }

  @Test
  void sqlExceptionInvalidatesCurrentConnection() throws Exception {
    FakeDatabaseConnection database = new FakeDatabaseConnection();
    DatabaseManager manager = newManager(settings -> database);
    Connection before = manager.withConnection(connection -> connection);

    SQLException error =
        assertThrows(
            SQLException.class,
            () ->
                manager.withConnection(
                    connection -> {
                      throw new SQLException("boom");
                    }));

    assertEquals("boom", error.getMessage());
    assertEquals(1, database.closeCalls());
    Connection after = manager.withConnection(connection -> connection);
    assertNotSame(before, after);
    assertEquals(2, database.opens());
  }

  @Test
  void reloadDoesNotReturnOldConnection() throws Exception {
    AtomicInteger created = new AtomicInteger();
    DatabaseManager manager =
        newManager(
            settings -> {
              created.incrementAndGet();
              return new FakeDatabaseConnection("reload-" + created.get());
            });

    Connection before = manager.withConnection(connection -> connection);
    manager.reload(null);
    Connection after = manager.withConnection(connection -> connection);

    assertNotSame(before, after);
    assertEquals(2, created.get());
  }

  @Test
  void reloadWaitsForRunningCallback() throws Exception {
    AtomicInteger created = new AtomicInteger();
    DatabaseManager manager =
        newManager(
            settings -> {
              created.incrementAndGet();
              return new FakeDatabaseConnection("blocked-reload-" + created.get());
            });
    assertEquals(1, created.get());

    CountDownLatch entered = new CountDownLatch(1);
    CountDownLatch release = new CountDownLatch(1);
    CountDownLatch reloadFinished = new CountDownLatch(1);
    AtomicReference<Throwable> failure = new AtomicReference<>();

    Thread holder =
        new Thread(
            () -> {
              try {
                manager.withConnection(
                    connection -> {
                      entered.countDown();
                      awaitLatch(release);
                      return null;
                    });
              } catch (Throwable t) {
                failure.set(t);
              }
            });
    holder.start();
    assertTrue(entered.await(5, TimeUnit.SECONDS));

    CountDownLatch reloadAttempted = new CountDownLatch(1);
    Thread reloader =
        new Thread(
            () -> {
              reloadAttempted.countDown();
              try {
                manager.reload(null);
                reloadFinished.countDown();
              } catch (Throwable t) {
                failure.set(t);
              }
            });
    reloader.start();
    assertTrue(reloadAttempted.await(5, TimeUnit.SECONDS));
    assertFalse(reloadFinished.await(200, TimeUnit.MILLISECONDS), "reload 不应在回调执行中完成");
    assertEquals(1, created.get(), "reload 不应在回调执行中打开新连接");

    release.countDown();
    holder.join(5000);
    reloader.join(5000);
    assertTrue(reloadFinished.await(5, TimeUnit.SECONDS));
    assertEquals(2, created.get());
    assertNull(failure.get());
  }
}
