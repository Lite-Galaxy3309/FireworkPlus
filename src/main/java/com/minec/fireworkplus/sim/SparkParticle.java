package com.minec.fireworkplus.sim;

/**
 * A server-simulated 1.20.1 firework spark. Colours are kept as floats because
 * the 1.12.2 redstone particle accepts RGB floats directly in the packet.
 */
final class SparkParticle {

    private static final double GRAVITY_FACTOR = 0.04D;
    private static final double FRICTION = 0.91D;
    private static final int TRAIL_REFRESH_AGE = 8;

    final int worldId;
    double x;
    double y;
    double z;
    double vx;
    double vy;
    double vz;
    private float r;
    private float g;
    private float b;
    private final float fadeR;
    private final float fadeG;
    private final float fadeB;
    private final boolean hasFade;
    final double gravity;
    final int lifetime;
    int age;
    final boolean flicker;
    final boolean trail;
    final boolean staticTrail;
    final int birthAge;

    SparkParticle(int worldId, double x, double y, double z, double vx, double vy, double vz,
                  float red, float green, float blue, float fadeR, float fadeG, float fadeB, boolean hasFade,
                  double gravity, int lifetime, boolean trail, boolean flicker, boolean staticTrail, int birthAge) {
        this.worldId = worldId;
        this.x = x;
        this.y = y;
        this.z = z;
        this.vx = vx;
        this.vy = vy;
        this.vz = vz;
        this.r = red;
        this.g = green;
        this.b = blue;
        this.fadeR = fadeR;
        this.fadeG = fadeG;
        this.fadeB = fadeB;
        this.hasFade = hasFade;
        this.gravity = gravity;
        this.lifetime = lifetime;
        this.age = birthAge;
        this.trail = trail;
        this.flicker = flicker;
        this.staticTrail = staticTrail;
        this.birthAge = birthAge;
    }

    /**
     * @return false when this particle reached the end of its lifetime and
     *         should be removed before rendering this tick
     */
    boolean tick() {
        this.age++;
        if (this.age >= this.lifetime) {
            return false;
        }
        this.vy -= GRAVITY_FACTOR * this.gravity;
        this.x += this.vx;
        this.y += this.vy;
        this.z += this.vz;
        this.vx *= FRICTION;
        this.vy *= FRICTION;
        this.vz *= FRICTION;
        if (this.age > this.lifetime / 2 && this.hasFade) {
            this.r += (this.fadeR - this.r) * 0.2F;
            this.g += (this.fadeG - this.g) * 0.2F;
            this.b += (this.fadeB - this.b) * 0.2F;
        }
        return true;
    }

    boolean shouldSpawnTrailChild() {
        return this.trail && this.age < this.lifetime / 2 && (this.age + this.lifetime) % 2 == 0;
    }

    SparkParticle makeTrailChild() {
        return new SparkParticle(this.worldId, this.x, this.y, this.z, 0.0D, 0.0D, 0.0D,
                this.r, this.g, this.b, this.fadeR, this.fadeG, this.fadeB, this.hasFade,
                this.gravity, this.lifetime, false, this.flicker, true, this.lifetime / 2);
    }

    boolean isVisibleByFlicker() {
        if (!this.flicker) {
            return true;
        }
        if (this.age < this.lifetime / 3) {
            return true;
        }
        return ((this.age + this.lifetime) / 3) % 2 == 0;
    }

    /**
     * Trail children are stationary and rendered with a long-lived 1.12.2
     * redstone particle, so they are refreshed once shortly after birth
     * instead of being resent every tick.
     */
    boolean shouldSendNetwork() {
        if (!this.staticTrail) {
            return true;
        }
        return this.age == this.birthAge || this.age == this.birthAge + TRAIL_REFRESH_AGE;
    }

    boolean isExpiredStationaryTrail() {
        return this.staticTrail && this.age >= this.birthAge + TRAIL_REFRESH_AGE;
    }

    float red() {
        return this.r;
    }

    float green() {
        return this.g;
    }

    float blue() {
        return this.b;
    }
}
