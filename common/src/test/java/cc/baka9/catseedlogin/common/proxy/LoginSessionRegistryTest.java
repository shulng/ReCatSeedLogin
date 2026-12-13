package cc.baka9.catseedlogin.common.proxy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LoginSessionRegistryTest {

  @Test
  void namesAreCaseInsensitive() {
    LoginSessionRegistry registry = new LoginSessionRegistry();
    registry.add("Alice");
    registry.add("ALICE");

    assertEquals(1, registry.size());
    assertEquals("ALICE", registry.snapshot().iterator().next());

    assertTrue(registry.contains("alice"));
    assertTrue(registry.contains("ALICE"));
    assertFalse(registry.contains("Bob"));

    registry.remove("aLiCe");
    assertFalse(registry.contains("Alice"));
  }

  @Test
  void snapshotIsACopyAndIgnoresNull() {
    LoginSessionRegistry registry = new LoginSessionRegistry();
    registry.add(null);
    registry.add("Alice");
    registry.add("Bob");

    assertEquals(2, registry.size());
    assertEquals(2, registry.snapshot().size());

    registry.clear();
    assertEquals(0, registry.size());
  }
}
