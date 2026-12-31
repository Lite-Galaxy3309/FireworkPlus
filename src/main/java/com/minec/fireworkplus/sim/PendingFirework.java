package com.minec.fireworkplus.sim;

import com.minec.fireworkplus.style.FireworkStyle;

/**
 * A scheduled rocket launch. The burst always happens at the requested target;
 * the launch point is solved backwards from the rocket flight duration.
 */
final class PendingFirework {

    final int worldId;
    final FireworkStyle style;
    final double targetX;
    final double targetY;
    final double targetZ;
    final double startX;
    final double startY;
    final double startZ;
    final double initialVx;
    final double initialVy;
    final double initialVz;
    final long launchTick;
    final long burstTick;
    final int flightTicks;
    final boolean silent;

    PendingFirework(int worldId, FireworkStyle style, double targetX, double targetY, double targetZ,
                    double startX, double startY, double startZ, double initialVx, double initialVy,
                    double initialVz, long launchTick, long burstTick, int flightTicks, boolean silent) {
        this.worldId = worldId;
        this.style = style;
        this.targetX = targetX;
        this.targetY = targetY;
        this.targetZ = targetZ;
        this.startX = startX;
        this.startY = startY;
        this.startZ = startZ;
        this.initialVx = initialVx;
        this.initialVy = initialVy;
        this.initialVz = initialVz;
        this.launchTick = launchTick;
        this.burstTick = burstTick;
        this.flightTicks = flightTicks;
        this.silent = silent;
    }
}
