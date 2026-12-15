package cc.baka9.catseedlogin.bukkit.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.bukkit.email.EmailCode;
import cc.baka9.catseedlogin.bukkit.email.EmailCodeStore;
import cc.baka9.catseedlogin.bukkit.testing.TestMessages;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.Executor;
import org.junit.jupiter.api.Test;

class EmailCodeDeliveryTest {
  @Test
  void emailCodeDurationIsFiveMinutes() {
    assertEquals(5 * 60 * 1000L, EmailCodeDelivery.EMAIL_CODE_DURATION);
  }

  @Test
  void deliverQueuesAsyncSendAndOnlyRunsSuccessCallbackOnSyncExecutor() {
    EmailCode code = newCode();
    List<String> events = new ArrayList<>();
    QueueExecutor async = new QueueExecutor();
    QueueExecutor sync = new QueueExecutor();
    EmailCodeDelivery delivery =
        new EmailCodeDelivery(
            (to, subject, content) -> events.add("send:" + to + "|" + subject + "|" + content),
            async,
            sync,
            TestMessages::resolve);

    delivery.deliver(
        code,
        "Alice",
        MessageKey.EMAIL_SUBJECT_BIND_EMAIL,
        MessageKey.EMAIL_BIND_EMAIL_CONTENT,
        () -> events.add("sent"),
        () -> events.add("failed"));

    assertEquals(0, events.size());
    assertEquals(1, async.tasks.size());
    assertEquals(0, sync.tasks.size());
    String expectedSend =
        "send:alice@example.com|"
            + TestMessages.resolve(MessageKey.EMAIL_SUBJECT_BIND_EMAIL)
            + "|"
            + TestMessages.resolve(
                MessageKey.EMAIL_BIND_EMAIL_CONTENT,
                code.getCode(),
                "Alice",
                code.getDurability() / (1000 * 60));
    async.runAll();
    assertEquals(Arrays.asList(expectedSend), events);
    assertEquals(1, sync.tasks.size());
    sync.runAll();
    assertEquals(Arrays.asList(expectedSend, "sent"), events);
    assertFalse(events.contains("failed"));
  }

  @Test
  void deliverRunsFailureCallbackOnSyncExecutorBeforePrintingStackTrace() throws Exception {
    List<String> events = new ArrayList<>();
    ByteArrayOutputStream captured = new ByteArrayOutputStream();
    PrintStream recorder =
        new PrintStream(captured, true, "UTF-8") {
          @Override
          public void println(Object value) {
            events.add("stderr");
            super.println(value);
          }

          @Override
          public void println(String value) {
            events.add("stderr");
            super.println(value);
          }
        };
    PrintStream original = System.err;
    System.setErr(recorder);
    try {
      EmailCodeDelivery delivery =
          new EmailCodeDelivery(
              (to, subject, content) -> {
                events.add("send");
                throw new IllegalStateException("boom");
              },
              task -> {
                events.add("async");
                task.run();
              },
              task -> {
                events.add("sync");
                task.run();
              },
              TestMessages::resolve);
      delivery.deliver(
          newCode(),
          "Alice",
          MessageKey.EMAIL_SUBJECT_BIND_EMAIL,
          MessageKey.EMAIL_BIND_EMAIL_CONTENT,
          () -> events.add("sent"),
          () -> events.add("failed"));
    } finally {
      System.setErr(original);
      recorder.close();
    }

    assertEquals(Arrays.asList("async", "send", "sync", "failed", "stderr"), events.subList(0, 5));
    assertFalse(events.contains("sent"));
    assertTrue(captured.toString("UTF-8").contains("java.lang.IllegalStateException: boom"));
  }

  @Test
  void deliverTreatsSuccessCallbackFailureAsSendFailure() throws Exception {
    List<String> events = new ArrayList<>();
    ByteArrayOutputStream captured = new ByteArrayOutputStream();
    PrintStream original = System.err;
    System.setErr(new PrintStream(captured, true, "UTF-8"));
    try {
      EmailCodeDelivery delivery =
          new EmailCodeDelivery(
              (to, subject, content) -> events.add("send"),
              Runnable::run,
              task -> {
                events.add("sync");
                task.run();
              },
              TestMessages::resolve);
      delivery.deliver(
          newCode(),
          "Alice",
          MessageKey.EMAIL_SUBJECT_BIND_EMAIL,
          MessageKey.EMAIL_BIND_EMAIL_CONTENT,
          () -> {
            events.add("sent");
            throw new IllegalStateException("callback");
          },
          () -> events.add("failed"));
    } finally {
      System.setErr(original);
    }

    assertEquals(Arrays.asList("send", "sync", "sent", "sync", "failed"), events);
    assertTrue(captured.toString("UTF-8").contains("java.lang.IllegalStateException: callback"));
  }

  private static EmailCode newCode() {
    return new EmailCodeStore()
        .create(
            "Alice",
            "alice@example.com",
            EmailCodeDelivery.EMAIL_CODE_DURATION,
            EmailCode.Type.Bind);
  }

  private static final class QueueExecutor implements Executor {
    final List<Runnable> tasks = new ArrayList<>();

    @Override
    public void execute(Runnable task) {
      tasks.add(task);
    }

    void runAll() {
      while (!tasks.isEmpty()) {
        tasks.remove(0).run();
      }
    }
  }
}
