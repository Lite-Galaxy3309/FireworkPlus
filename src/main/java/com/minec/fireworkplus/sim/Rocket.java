package com.minec.fireworkplus.sim;

import com.minec.fireworkplus.style.FireworkStyle;

/**
 * A server-simulated rocket that follows the 1.20.1 motion equations.
 */
final class Rocket {

    final int worldId;
    final FireworkStyle style;
    final double targetX;
    final double targetY;
    final double targetZ;
    final boolean silent;
    double x;
    double y;
    double z;
    double vx;
    double vy;
    double vz;
    int ticksLeft;

    Rocket(PendingFirework pending) {
        this.worldId = pending.worldId;
        this.style = pending.style;
        this.targetX = pending.targetX;
        this.targetY = pending.targetY;
        this.targetZ = pending.targetZ;
        this.silent = pending.silent;
        this.x = pending.startX;
        this.y = pending.startY;
        this.z = pending.startZ;
        this.vx = pending.initialVx;
        this.vy = pending.initialVy;
        this.vz = pending.initialVz;
        this.ticksLeft = pending.flightTicks;
    }
}
