package com.minec.fireworkplus.sim;

import com.minec.fireworkplus.style.BurstLayer;
import com.minec.fireworkplus.style.FireworkStyle;

import java.util.List;

/**
 * State of one multi-layer burst, mirroring {@code FireworkParticles.Starter}:
 * layers are fired two ticks apart, and any flicker layer delays the twinkle
 * sound by fifteen additional ticks.
 */
final class Burst {

    final int worldId;
    final FireworkStyle style;
    final List<BurstLayer> layers;
    final double x;
    final double y;
    final double z;
    final double rocketVx;
    final double rocketVy;
    final double rocketVz;
    final boolean silent;
    final int[] layerOffsets;
    final int twinkleTick;
    final boolean anyFlicker;
    final boolean largeBlast;
    int age = -1;
    int nextLayer;
    boolean blastPlayed;
    boolean twinklePlayed;

    Burst(int worldId, FireworkStyle style, double x, double y, double z,
          double rocketVx, double rocketVy, double rocketVz, boolean silent) {
        this.worldId = worldId;
        this.style = style;
        this.layers = style.getLayers();
        this.x = x;
        this.y = y;
        this.z = z;
        this.rocketVx = rocketVx;
        this.rocketVy = rocketVy;
        this.rocketVz = rocketVz;
        this.silent = silent;
        this.anyFlicker = style.hasFlicker();
        this.largeBlast = this.layers.size() >= 3 || style.hasLargeBall();

        this.layerOffsets = new int[this.layers.size()];
        this.layerOffsets[0] = 0;
        for (int i = 1; i < this.layers.size(); ++i) {
            this.layerOffsets[i] = this.layerOffsets[i - 1] + 2
                    + this.layers.get(i).getDelayTicks();
        }
        int lastOffset = this.layerOffsets[this.layerOffsets.length - 1];
        this.twinkleTick = lastOffset + 2 + (this.anyFlicker ? 15 : 0);
    }
}
