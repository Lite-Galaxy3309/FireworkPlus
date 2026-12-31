package com.minec.fireworkplus.command;

/**
 * The location of a command sender, captured at command time. Kept free of
 * Bukkit types so command parsing can be unit-tested.
 */
public final class SourcePosition {

    private final String worldName;
    private final double x;
    private final double y;
    private final double z;

    public SourcePosition(String worldName, double x, double y, double z) {
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public String getWorldName() {
        return this.worldName;
    }

    public double getX() {
        return this.x;
    }

    public double getY() {
        return this.y;
    }

    public double getZ() {
        return this.z;
    }
}
