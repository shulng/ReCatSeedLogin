package cc.baka9.catseedlogin.bukkit.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import cc.baka9.catseedlogin.common.i18n.MessageKey;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import org.junit.jupiter.api.Test;

class AdminWhitelistApplicationServiceTest {
  @Test
  void infoSendsHeaderThenPatternsInOrder() {
    FakePort port = new FakePort("^a$", "^b$");
    List<String> messages = new ArrayList<>();

    assertTrue(new AdminWhitelistApplicationService(port).info(messages::add));

    assertEquals(
        Arrays.asList(
            MessageKey.ADMIN_COMMAND_WHITELIST_INFO.get(), "^a$", "^b$"),
        messages);
    assertEquals(0, port.reloadCalls);
    assertTrue(port.setCalls.isEmpty());
  }

  @Test
  void infoWithEmptyWhiteListSendsOnlyHeader() {
    List<String> messages = new ArrayList<>();

    assertTrue(new AdminWhitelistApplicationService(new FakePort()).info(messages::add));

    assertEquals(Arrays.asList(MessageKey.ADMIN_COMMAND_WHITELIST_INFO.get()), messages);
  }

  @Test
  void addAppendsPatternSavesAndReloads() {
    FakePort port = new FakePort("^a$");
    List<String> messages = new ArrayList<>();

    assertTrue(new AdminWhitelistApplicationService(port).add(messages::add, "^new$"));

    assertEquals(Arrays.asList("^a$", "^new$"), port.setCalls.get(0));
    assertEquals(1, port.setCalls.size());
    assertEquals(1, port.reloadCalls);
    assertEquals(Arrays.asList(MessageKey.ADMIN_COMMAND_WHITELIST_ADDED.get("^new$")), messages);
    assertEquals(1, port.patterns.size());
  }

  @Test
  void addRejectsDuplicatePatternWithoutSaving() {
    FakePort port = new FakePort("^a$");
    List<String> messages = new ArrayList<>();

    assertTrue(new AdminWhitelistApplicationService(port).add(messages::add, "^a$"));

    assertEquals(
        Arrays.asList(MessageKey.ADMIN_COMMAND_WHITELIST_ALREADY_EXISTS.get("^a$")), messages);
    assertTrue(port.setCalls.isEmpty());
    assertEquals(0, port.reloadCalls);
  }

  @Test
  void addRejectsInvalidPatternBeforeAnyChange() {
    FakePort port = new FakePort("^a$");
    List<String> messages = new ArrayList<>();

    assertThrows(
        PatternSyntaxException.class,
        () -> new AdminWhitelistApplicationService(port).add(messages::add, "("));

    assertTrue(messages.isEmpty());
    assertTrue(port.setCalls.isEmpty());
    assertEquals(0, port.reloadCalls);
  }

  @Test
  void addComparesPatternTextInsteadOfRegexMatch() {
    FakePort port = new FakePort("^a$");
    List<String> messages = new ArrayList<>();

    assertTrue(new AdminWhitelistApplicationService(port).add(messages::add, "a"));

    assertEquals(Arrays.asList("^a$", "a"), port.setCalls.get(0));
    assertEquals(Arrays.asList(MessageKey.ADMIN_COMMAND_WHITELIST_ADDED.get("a")), messages);
  }

  @Test
  void deleteRemovesAllEqualPatternsSavesAndReloads() {
    FakePort port = new FakePort("^a$", "^a$", "^b$");
    List<String> messages = new ArrayList<>();

    assertTrue(new AdminWhitelistApplicationService(port).delete(messages::add, "^a$"));

    assertEquals(Arrays.asList("^b$"), port.setCalls.get(0));
    assertEquals(1, port.setCalls.size());
    assertEquals(1, port.reloadCalls);
    assertEquals(Arrays.asList(MessageKey.ADMIN_COMMAND_WHITELIST_REMOVED.get("^a$")), messages);
  }

  @Test
  void deleteMissingPatternReportsMissingWithoutSaving() {
    FakePort port = new FakePort("^a$");
    List<String> messages = new ArrayList<>();

    assertTrue(new AdminWhitelistApplicationService(port).delete(messages::add, "^b$"));

    assertEquals(
        Arrays.asList(MessageKey.ADMIN_COMMAND_WHITELIST_NOT_EXISTS.get("^b$")), messages);
    assertTrue(port.setCalls.isEmpty());
    assertEquals(0, port.reloadCalls);
  }

  @Test
  void deleteDoesNotCompileRegexArgument() {
    FakePort port = new FakePort("^a$");
    List<String> messages = new ArrayList<>();

    assertTrue(new AdminWhitelistApplicationService(port).delete(messages::add, "("));

    assertEquals(Arrays.asList(MessageKey.ADMIN_COMMAND_WHITELIST_NOT_EXISTS.get("(")), messages);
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
