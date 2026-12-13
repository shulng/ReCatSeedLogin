package cc.baka9.catseedlogin.common.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.Test;

class LoginPlayerTest {

  @Test
  void equalityUsesNameOnly() {
    LoginPlayer first = new LoginPlayer("Alice", "password-a");
    LoginPlayer second = new LoginPlayer("Alice", "password-b");
    LoginPlayer third = new LoginPlayer("Bob", "password-a");

    assertEquals(first, second);
    assertEquals(first.hashCode(), second.hashCode());
    assertFalse(first.equals(third));
  }

  @Test
  void ipsAreSplitAndEmptyValuesReturnEmptyList() {
    LoginPlayer player = new LoginPlayer("Alice", "password");
    assertEquals(Collections.emptyList(), player.getIpsList());

    player.setIps("127.0.0.1;10.0.0.2");
    assertEquals(Arrays.asList("127.0.0.1", "10.0.0.2"), player.getIpsList());
  }

  @Test
  void copyIsIndependentSnapshot() {
    LoginPlayer source = new LoginPlayer("Alice", "password");
    source.setEmail("alice@example.com");
    source.setIps("127.0.0.1");
    source.setLastAction(42L);
    source.setLocation("world:0:64:0");
    source.setTotpSecret("secret");
    source.setTotpEnabled(true);

    LoginPlayer copy = source.copy();

    assertNotSame(source, copy);
    assertEquals(source.getName(), copy.getName());
    assertEquals(source.getEmail(), copy.getEmail());
    assertEquals(source.getIps(), copy.getIps());
    assertEquals(source.getLastAction(), copy.getLastAction());
    assertEquals(source.getLocation(), copy.getLocation());
    assertEquals(source.getTotpSecret(), copy.getTotpSecret());
    assertTrue(copy.isTotpEnabled());
  }
}
