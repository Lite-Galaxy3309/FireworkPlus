package com.minec.fireworkplus.style;

import java.util.Locale;

/**
 * All burst shape primitives. The first five are the exact Java Edition 1.20.1
 * firework star shapes; the others are procedural shapes used by custom shells.
 */
public enum ShapeType {

    SMALL_BALL("small_ball", true, 0.25D, 0, 0.0D),
    LARGE_BALL("large_ball", true, 0.5D, 0, 0.0D),
    STAR("star", true, 0.5D, 0, 0.0D),
    CREEPER("creeper", true, 0.5D, 0, 0.0D),
    BURST("burst", true, 0.5D, 0, 0.0D),

    RING("ring", false, 0.55D, 80, 0.02D),
    HEART("heart", false, 0.55D, 80, 0.02D),
    STAR5("star5", false, 0.55D, 80, 0.02D),
    SPHERE("sphere", false, 0.55D, 120, 0.04D),
    CUBE("cube", false, 0.5D, 96, 0.02D),
    SPIRAL("spiral", false, 0.55D, 100, 0.02D),
    SNOWFLAKE("snowflake", false, 0.5D, 84, 0.02D),
    PALM("palm", false, 0.48D, 84, 0.03D),
    CUSTOM("custom", false, 0.5D, 1, 0.02D);

    private final String id;
    private final boolean vanilla;
    private final double defaultSpeed;
    private final int defaultCount;
    private final double defaultJitter;

    ShapeType(String id, boolean vanilla, double defaultSpeed, int defaultCount, double defaultJitter) {
        this.id = id;
        this.vanilla = vanilla;
        this.defaultSpeed = defaultSpeed;
        this.defaultCount = defaultCount;
        this.defaultJitter = defaultJitter;
    }

    public String getId() {
        return this.id;
    }

    public boolean isVanilla() {
        return this.vanilla;
    }

    public double getDefaultSpeed() {
        return this.defaultSpeed;
    }

    public int getDefaultCount() {
        return this.defaultCount;
    }

    public double getDefaultJitter() {
        return this.defaultJitter;
    }

    /**
     * @return the shape or {@code null} when the name is unknown
     */
    public static ShapeType fromName(String raw) {
        if (raw == null) {
            return null;
        }
        String name = raw.trim().toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        if ("small".equals(name) || "smallball".equals(name) || "ball".equals(name)) {
            return SMALL_BALL;
        }
        if ("large".equals(name) || "largeball".equals(name) || "big_ball".equals(name) || "big".equals(name)) {
            return LARGE_BALL;
        }
        if ("vanilla_star".equals(name)) {
            return STAR;
        }
        if ("pentagram".equals(name) || "five_star".equals(name) || "star_5".equals(name)) {
            return STAR5;
        }
        if ("globe".equals(name)) {
            return SPHERE;
        }
        if ("galaxy".equals(name)) {
            return SPIRAL;
        }
        for (ShapeType type : values()) {
            if (type.id.equals(name)) {
                return type;
            }
        }
        return null;
    }
}
