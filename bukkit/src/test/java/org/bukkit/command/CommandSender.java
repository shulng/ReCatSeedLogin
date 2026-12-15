package org.bukkit.command;

/** Test-only minimal stand-in for the Paper API type (the test classpath has no paper-api). */
public interface CommandSender {
  void sendMessage(String message);
}
