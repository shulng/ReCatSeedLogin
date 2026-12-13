package cc.baka9.catseedlogin.common.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;

class TabCompleteUtilTest {

  @Test
  void filterIsCaseInsensitiveAndPreservesCandidateOrder() {
    assertEquals(
        Arrays.asList("reload", "register"),
        TabCompleteUtil.filter(Arrays.asList("reload", "login", "register"), "RE"));
  }

  @Test
  void emptyPrefixReturnsAllCandidates() {
    assertEquals(
        Arrays.asList("reload", "login"),
        TabCompleteUtil.filter(Arrays.asList("reload", "login"), null));
    assertEquals(Collections.emptyList(), TabCompleteUtil.filter((String[]) null, "re"));
  }

  @Test
  void lastArgReturnsCurrentArgument() {
    assertEquals("", TabCompleteUtil.lastArg(null));
    assertEquals("third", TabCompleteUtil.lastArg(new String[] {"first", "second", "third"}));
  }
}
