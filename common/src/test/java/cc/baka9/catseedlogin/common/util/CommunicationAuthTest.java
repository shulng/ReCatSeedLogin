package cc.baka9.catseedlogin.common.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class CommunicationAuthTest {

  @Test
  void hmacSha256UsesLowercaseHex() {
    assertEquals(
        "f7bc83f430538424b13298e6aa6fb143ef4d59a14946175997479dbc2d1a3cd8",
        CommunicationAuth.encryption("key", "The quick brown fox jumps over the lazy dog"));
  }

  @Test
  void emptyKeyIsRejected() {
    assertThrows(IllegalArgumentException.class, () -> CommunicationAuth.encryption("", "data"));
  }
}
