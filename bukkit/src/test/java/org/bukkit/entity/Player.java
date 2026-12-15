package org.bukkit.entity;

import org.bukkit.Location;
import org.bukkit.command.CommandSender;

/** Test-only minimal stand-in for the Paper API type (the test classpath has no paper-api). */
public interface Player extends CommandSender {
  Location getLocation();
}
