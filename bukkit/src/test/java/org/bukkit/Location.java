package org.bukkit;

/** Test-only minimal stand-in for the Paper API type (the test classpath has no paper-api). */
public final class Location {
  private final Object world;
  private final double x;
  private final double y;
  private final double z;

  public Location(Object world, double x, double y, double z) {
    this.world = world;
    this.x = x;
    this.y = y;
    this.z = z;
  }

  public Object getWorld() {
    return world;
  }

  public double getX() {
    return x;
  }

  public double getY() {
    return y;
  }

  public double getZ() {
    return z;
  }
}
