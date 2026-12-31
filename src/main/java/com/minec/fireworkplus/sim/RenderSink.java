package com.minec.fireworkplus.sim;

/**
 * Receives abstract rendering instructions from the pure simulation. The
 * Bukkit adapter turns these into packets/sounds; tests can record them.
 */
public interface RenderSink {

    void redstone(int worldId, double x, double y, double z, float red, float green, float blue);

    void spark(int worldId, double x, double y, double z, double vx, double vy, double vz);

    void crit(int worldId, double x, double y, double z, int count, double spread, double speed);

    void launchSound(int worldId, double x, double y, double z);

    void blastSound(int worldId, double x, double y, double z, boolean large);

    void twinkleSound(int worldId, double x, double y, double z);
}
