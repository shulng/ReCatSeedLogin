package cc.baka9.catseedlogin.bukkit.protocol;

import java.util.Objects;
import java.util.function.Consumer;

/** 只记住自己注册的单个 packet listener，撤销时只移除同一个实例。 */
final class PacketListenerRegistration<T> {
  private final Consumer<T> adder;
  private final Consumer<T> remover;
  private T listener;

  PacketListenerRegistration(Consumer<T> adder, Consumer<T> remover) {
    this.adder = Objects.requireNonNull(adder, "adder");
    this.remover = Objects.requireNonNull(remover, "remover");
  }

  void register(T listener) {
    Objects.requireNonNull(listener, "listener");
    adder.accept(listener);
    this.listener = listener;
  }

  void unregister() {
    T current = listener;
    if (current == null) return;
    listener = null;
    remover.accept(current);
  }

  boolean isRegistered() {
    return listener != null;
  }

  T get() {
    return listener;
  }
}
