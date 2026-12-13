package cc.baka9.catseedlogin.common.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

class TotpRecoveryCodeTest {

  @Test
  void normalizeRemovesSeparatorsAndUppercases() {
    assertEquals("ABCDEF123456", TotpRecoveryCode.normalize("ab-cd ef_12.34-56"));
    assertEquals("", TotpRecoveryCode.normalize(null));
  }

  @Test
  void emptyStoredHashNeverMatches() {
    assertFalse(TotpRecoveryCode.matches("Alice", "ABCDEF", null));
    assertFalse(TotpRecoveryCode.matches("Alice", "ABCDEF", ""));
  }
}
