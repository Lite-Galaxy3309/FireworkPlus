package com.minec.fireworkplus.style;

import com.minec.fireworkplus.util.ColorUtil;
import com.minec.fireworkplus.util.Vec3;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * One explosion layer of a firework style.
 *
 * <p>The fields {@link #scale}, {@link #trail}, {@link #flicker} correspond to
 * vanilla Firework Star NBT (Explosion/Type, Trail, Flicker). The additional
 * fields let custom styles tune speed, density, gravity and lifetime without
 * changing the vanilla defaults.</p>
 */
public final class BurstLayer {

    private final ShapeType shape;
    private final List<Integer> colors;
    private final List<Integer> fadeColors;
    private final boolean trail;
    private final boolean flicker;
    private final double scale;
    private final double speed;
    private final int count;
    private final double jitter;
    private final int delayTicks;
    private final double gravity;
    private final int lifetimeBase;
    private final double yawDegrees;
    private final double tiltDegrees;
    private final String plane;
    private final List<Vec3> customVectors;

    private BurstLayer(Builder builder) {
        this.shape = builder.shape;
        this.colors = Collections.unmodifiableList(new ArrayList<Integer>(builder.colors));
        this.fadeColors = Collections.unmodifiableList(new ArrayList<Integer>(builder.fadeColors));
        this.trail = builder.trail;
        this.flicker = builder.flicker;
        this.scale = builder.scale;
        this.speed = builder.speed;
        this.count = builder.count;
        this.jitter = builder.jitter;
        this.delayTicks = builder.delayTicks;
        this.gravity = builder.gravity;
        this.lifetimeBase = builder.lifetimeBase;
        this.yawDegrees = builder.yawDegrees;
        this.tiltDegrees = builder.tiltDegrees;
        this.plane = builder.plane;
        this.customVectors = Collections.unmodifiableList(new ArrayList<Vec3>(builder.customVectors));
    }

    public static Builder builder(ShapeType shape) {
        return new Builder(shape);
    }

    public ShapeType getShape() {
        return this.shape;
    }

    public List<Integer> getColors() {
        return this.colors;
    }

    public List<Integer> getFadeColors() {
        return this.fadeColors;
    }

    public boolean hasFade() {
        return !this.fadeColors.isEmpty();
    }

    public boolean isTrail() {
        return this.trail;
    }

    public boolean isFlicker() {
        return this.flicker;
    }

    public double getScale() {
        return this.scale;
    }

    public double getSpeed() {
        return this.speed;
    }

    public int getCount() {
        return this.count;
    }

    public double getJitter() {
        return this.jitter;
    }

    public int getDelayTicks() {
        return this.delayTicks;
    }

    public double getGravity() {
        return this.gravity;
    }

    public int getLifetimeBase() {
        return this.lifetimeBase;
    }

    public double getYawDegrees() {
        return this.yawDegrees;
    }

    public double getTiltDegrees() {
        return this.tiltDegrees;
    }

    public String getPlane() {
        return this.plane;
    }

    public List<Vec3> getCustomVectors() {
        return this.customVectors;
    }

    /**
     * Returns a copy with command line overrides applied. {@code null} means
     * "leave the style value untouched".
     */
    public BurstLayer withOverrides(List<Integer> newColors, List<Integer> newFadeColors,
                                    Boolean newTrail, Boolean newFlicker, Double newScale) {
        Builder builder = new Builder(this.shape);
        builder.colors = newColors == null ? this.colors : new ArrayList<Integer>(newColors);
        builder.fadeColors = newFadeColors == null ? this.fadeColors : new ArrayList<Integer>(newFadeColors);
        builder.trail = newTrail == null ? this.trail : newTrail.booleanValue();
        builder.flicker = newFlicker == null ? this.flicker : newFlicker.booleanValue();
        builder.scale = newScale == null ? this.scale : newScale.doubleValue();
        builder.speed = this.speed;
        builder.count = this.count;
        builder.jitter = this.jitter;
        builder.delayTicks = this.delayTicks;
        builder.gravity = this.gravity;
        builder.lifetimeBase = this.lifetimeBase;
        builder.yawDegrees = this.yawDegrees;
        builder.tiltDegrees = this.tiltDegrees;
        builder.plane = this.plane;
        builder.customVectors = new ArrayList<Vec3>(this.customVectors);
        return builder.build();
    }

    /**
     * Effective colours, falling back to the vanilla no-colour value.
     */
    public List<Integer> effectiveColors() {
        if (this.colors.isEmpty()) {
            return Collections.singletonList(Integer.valueOf(ColorUtil.VANILLA_BLACK));
        }
        return this.colors;
    }

    public static final class Builder {

        private final ShapeType shape;
        private List<Integer> colors = new ArrayList<Integer>();
        private List<Integer> fadeColors = new ArrayList<Integer>();
        private boolean trail;
        private boolean flicker;
        private double scale = 1.0D;
        private double speed;
        private int count;
        private double jitter;
        private int delayTicks;
        private double gravity = 0.1D;
        private int lifetimeBase = 48;
        private double yawDegrees;
        private double tiltDegrees;
        private String plane = "xy";
        private List<Vec3> customVectors = new ArrayList<Vec3>();

        private Builder(ShapeType shape) {
            if (shape == null) {
                throw new IllegalArgumentException("shape 不能为空");
            }
            this.shape = shape;
            this.speed = shape.getDefaultSpeed();
            this.count = Math.max(1, shape.getDefaultCount());
            this.jitter = shape.getDefaultJitter();
        }

        public Builder colors(List<Integer> colors) {
            this.colors = colors == null ? new ArrayList<Integer>() : new ArrayList<Integer>(colors);
            return this;
        }

        public Builder fadeColors(List<Integer> fadeColors) {
            this.fadeColors = fadeColors == null ? new ArrayList<Integer>() : new ArrayList<Integer>(fadeColors);
            return this;
        }

        public Builder trail(boolean trail) {
            this.trail = trail;
            return this;
        }

        public Builder flicker(boolean flicker) {
            this.flicker = flicker;
            return this;
        }

        public Builder scale(double scale) {
            this.scale = scale;
            return this;
        }

        public Builder speed(double speed) {
            this.speed = speed;
            return this;
        }

        public Builder count(int count) {
            this.count = count;
            return this;
        }

        public Builder jitter(double jitter) {
            this.jitter = jitter;
            return this;
        }

        public Builder delayTicks(int delayTicks) {
            this.delayTicks = delayTicks;
            return this;
        }

        public Builder gravity(double gravity) {
            this.gravity = gravity;
            return this;
        }

        public Builder lifetimeBase(int lifetimeBase) {
            this.lifetimeBase = lifetimeBase;
            return this;
        }

        public Builder yawDegrees(double yawDegrees) {
            this.yawDegrees = yawDegrees;
            return this;
        }

        public Builder tiltDegrees(double tiltDegrees) {
            this.tiltDegrees = tiltDegrees;
            return this;
        }

        public Builder plane(String plane) {
            this.plane = plane == null ? "xy" : plane.trim().toLowerCase(Locale.ROOT);
            return this;
        }

        public Builder vectors(List<Vec3> vectors) {
            this.customVectors = vectors == null ? new ArrayList<Vec3>() : new ArrayList<Vec3>(vectors);
            return this;
        }

        public BurstLayer build() {
            if (!Double.isFinite(this.scale) || this.scale < 0.05D || this.scale > 4.0D) {
                throw new IllegalArgumentException("scale 必须在 0.05 到 4.0 之间");
            }
            if (!Double.isFinite(this.speed) || this.speed < 0.05D || this.speed > 2.0D) {
                throw new IllegalArgumentException("speed 必须在 0.05 到 2.0 之间");
            }
            if (this.count < 1 || this.count > 500) {
                throw new IllegalArgumentException("count 必须在 1 到 500 之间");
            }
            if (!Double.isFinite(this.jitter) || this.jitter < 0.0D || this.jitter > 1.0D) {
                throw new IllegalArgumentException("jitter 必须在 0 到 1 之间");
            }
            if (!Double.isFinite(this.tiltDegrees) || this.tiltDegrees < -180.0D || this.tiltDegrees > 180.0D) {
                throw new IllegalArgumentException("tilt 必须在 -180 到 180 度之间");
            }
            if (this.delayTicks < 0 || this.delayTicks > 200) {
                throw new IllegalArgumentException("delay 必须在 0 到 200 tick 之间");
            }
            if (!Double.isFinite(this.gravity) || this.gravity < 0.0D || this.gravity > 1.0D) {
                throw new IllegalArgumentException("gravity 必须在 0 到 1 之间");
            }
            if (this.lifetimeBase < 8 || this.lifetimeBase > 400) {
                throw new IllegalArgumentException("lifetime 必须在 8 到 400 之间");
            }
            if (!"xy".equals(this.plane) && !"xz".equals(this.plane) && !"yz".equals(this.plane)) {
                throw new IllegalArgumentException("plane 只能是 xy、xz 或 yz");
            }
            if (this.shape == ShapeType.CUSTOM) {
                if (this.customVectors.isEmpty()) {
                    throw new IllegalArgumentException("custom 形状必须提供 vectors 列表");
                }
                if (this.customVectors.size() > 2000) {
                    throw new IllegalArgumentException("custom 形状最多 2000 个向量");
                }
                for (Vec3 vector : this.customVectors) {
                    if (vector == null || !vector.isFinite()) {
                        throw new IllegalArgumentException("custom vectors 含有无效坐标");
                    }
                }
            }
            return new BurstLayer(this);
        }
    }
}
