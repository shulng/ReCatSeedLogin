package cc.baka9.catseedlogin.bukkit.protocol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class PacketListenerRegistrationTest {
  @Test
  void unregisterRemovesTheSameListenerInstanceItRegistered() {
    List<Object> added = new ArrayList<>();
    List<Object> removed = new ArrayList<>();
    PacketListenerRegistration<Object> registration =
        new PacketListenerRegistration<>(added::add, removed::add);
    Object own = new Object();

    registration.register(own);

    assertTrue(registration.isRegistered());
    assertSame(own, registration.get());
    assertEquals(Collections.singletonList(own), added);

    registration.unregister();

    assertFalse(registration.isRegistered());
    assertEquals(Collections.singletonList(own), removed);
  }

  @Test
  void unregisterOnlyRemovesItsOwnListener() {
    List<Object> removed = new ArrayList<>();
    PacketListenerRegistration<Object> first =
        new PacketListenerRegistration<>(ignored -> {}, removed::add);
    PacketListenerRegistration<Object> second =
        new PacketListenerRegistration<>(ignored -> {}, removed::add);
    Object firstListener = new Object();
    Object secondListener = new Object();
    first.register(firstListener);
    second.register(secondListener);

    first.unregister();

    assertEquals(Collections.singletonList(firstListener), removed);
    assertFalse(first.isRegistered());
    assertTrue(second.isRegistered());
    assertSame(secondListener, second.get());
  }

  @Test
  void unregisterWithoutRegisterIsNoOp() {
    List<Object> removed = new ArrayList<>();
    PacketListenerRegistration<Object> registration =
        new PacketListenerRegistration<>(ignored -> {}, removed::add);

    registration.unregister();

    assertTrue(removed.isEmpty());
    assertFalse(registration.isRegistered());
  }
}
