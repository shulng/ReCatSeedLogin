package cc.baka9.catseedlogin.bukkit.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.bukkit.testing.TestMessages;
import cc.baka9.catseedlogin.common.i18n.MessageKey;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import org.junit.jupiter.api.Test;

class AdminWhitelistApplicationServiceTest {
  @Test
  void infoSendsHeaderThenPatternsInOrder() {
    FakePort port = new FakePort("^a$", "^b$");
    List<String> messages = new ArrayList<>();

    assertTrue(
        new AdminWhitelistApplicationService(port, TestMessages::resolve).info(messages::add));

    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.ADMIN_COMMAND_WHITELIST_INFO), "^a$", "^b$"),
        messages);
    assertEquals(0, port.reloadCalls);
    assertTrue(port.setCalls.isEmpty());
  }

  @Test
  void infoWithEmptyWhiteListSendsOnlyHeader() {
    List<String> messages = new ArrayList<>();

    assertTrue(
        new AdminWhitelistApplicationService(new FakePort(), TestMessages::resolve)
            .info(messages::add));

    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.ADMIN_COMMAND_WHITELIST_INFO)), messages);
  }

  @Test
  void addAppendsPatternSavesAndReloads() {
    FakePort port = new FakePort("^a$");
    List<String> messages = new ArrayList<>();

    assertTrue(
        new AdminWhitelistApplicationService(port, TestMessages::resolve)
            .add(messages::add, "^new$"));

    assertEquals(Arrays.asList("^a$", "^new$"), port.setCalls.get(0));
    assertEquals(1, port.setCalls.size());
    assertEquals(1, port.reloadCalls);
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.ADMIN_COMMAND_WHITELIST_ADDED, "^new$")),
        messages);
    assertEquals(1, port.patterns.size());
  }

  @Test
  void addRejectsDuplicatePatternWithoutSaving() {
    FakePort port = new FakePort("^a$");
    List<String> messages = new ArrayList<>();

    assertTrue(
        new AdminWhitelistApplicationService(port, TestMessages::resolve)
            .add(messages::add, "^a$"));

    assertEquals(
        Arrays.asList(
            TestMessages.resolve(MessageKey.ADMIN_COMMAND_WHITELIST_ALREADY_EXISTS, "^a$")),
        messages);
    assertTrue(port.setCalls.isEmpty());
    assertEquals(0, port.reloadCalls);
  }

  @Test
  void addRejectsInvalidPatternBeforeAnyChange() {
    FakePort port = new FakePort("^a$");
    List<String> messages = new ArrayList<>();

    assertThrows(
        PatternSyntaxException.class,
        () ->
            new AdminWhitelistApplicationService(port, TestMessages::resolve)
                .add(messages::add, "("));

    assertTrue(messages.isEmpty());
    assertTrue(port.setCalls.isEmpty());
    assertEquals(0, port.reloadCalls);
  }

  @Test
  void addComparesPatternTextInsteadOfRegexMatch() {
    FakePort port = new FakePort("^a$");
    List<String> messages = new ArrayList<>();

    assertTrue(
        new AdminWhitelistApplicationService(port, TestMessages::resolve).add(messages::add, "a"));

    assertEquals(Arrays.asList("^a$", "a"), port.setCalls.get(0));
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.ADMIN_COMMAND_WHITELIST_ADDED, "a")),
        messages);
  }

  @Test
  void deleteRemovesAllEqualPatternsSavesAndReloads() {
    FakePort port = new FakePort("^a$", "^a$", "^b$");
    List<String> messages = new ArrayList<>();

    assertTrue(
        new AdminWhitelistApplicationService(port, TestMessages::resolve)
            .delete(messages::add, "^a$"));

    assertEquals(Arrays.asList("^b$"), port.setCalls.get(0));
    assertEquals(1, port.setCalls.size());
    assertEquals(1, port.reloadCalls);
    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.ADMIN_COMMAND_WHITELIST_REMOVED, "^a$")),
        messages);
  }

  @Test
  void deleteMissingPatternReportsMissingWithoutSaving() {
    FakePort port = new FakePort("^a$");
    List<String> messages = new ArrayList<>();

    assertTrue(
        new AdminWhitelistApplicationService(port, TestMessages::resolve)
            .delete(messages::add, "^b$"));

    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.ADMIN_COMMAND_WHITELIST_NOT_EXISTS, "^b$")),
        messages);
    assertTrue(port.setCalls.isEmpty());
    assertEquals(0, port.reloadCalls);
  }

  @Test
  void deleteDoesNotCompileRegexArgument() {
    FakePort port = new FakePort("^a$");
    List<String> messages = new ArrayList<>();

    assertTrue(
        new AdminWhitelistApplicationService(port, TestMessages::resolve)
            .delete(messages::add, "("));

    assertEquals(
        Arrays.asList(TestMessages.resolve(MessageKey.ADMIN_COMMAND_WHITELIST_NOT_EXISTS, "(")),
        messages);
    assertTrue(port.setCalls.isEmpty());
  }

  private static final class FakePort implements AdminWhitelistApplicationService.Port {
    private final List<Pattern> patterns = new ArrayList<>();
    private final List<List<String>> setCalls = new ArrayList<>();
    private int reloadCalls;

    FakePort(String... regexes) {
      for (String regex : regexes) {
        patterns.add(Pattern.compile(regex));
      }
    }

    @Override
    public List<Pattern> getCommandWhiteList() {
      return patterns;
    }

    @Override
    public void setCommandWhiteList(List<String> patterns) {
      setCalls.add(new ArrayList<>(patterns));
    }

    @Override
    public void reload() {
      reloadCalls++;
    }
  }
}
