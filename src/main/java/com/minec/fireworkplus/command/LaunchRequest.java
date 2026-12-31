package com.minec.fireworkplus.command;

import java.util.List;

/**
 * A fully validated launch request built from command arguments.
 */
public final class LaunchRequest {

    private final String typeSpec;
    private final String worldName;
    private final double x;
    private final double y;
    private final double z;
    private final double countdownSeconds;
    private final int count;
    private final double intervalSeconds;
    private final List<Integer> colorsOverride;
    private final List<Integer> fadeOverride;
    private final Boolean trailOverride;
    private final Boolean flickerOverride;
    private final Double scaleOverride;
    private final boolean silent;

    public LaunchRequest(String typeSpec, String worldName, double x, double y, double z,
                         double countdownSeconds, int count, double intervalSeconds,
                         List<Integer> colorsOverride, List<Integer> fadeOverride,
                         Boolean trailOverride, Boolean flickerOverride, Double scaleOverride,
                         boolean silent) {
        this.typeSpec = typeSpec;
        this.worldName = worldName;
        this.x = x;
        this.y = y;
        this.z = z;
        this.countdownSeconds = countdownSeconds;
        this.count = count;
        this.intervalSeconds = intervalSeconds;
        this.colorsOverride = colorsOverride;
        this.fadeOverride = fadeOverride;
        this.trailOverride = trailOverride;
        this.flickerOverride = flickerOverride;
        this.scaleOverride = scaleOverride;
        this.silent = silent;
    }

    public String getTypeSpec() {
        return this.typeSpec;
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

    public double getCountdownSeconds() {
        return this.countdownSeconds;
    }

    public int getCount() {
        return this.count;
    }

    public double getIntervalSeconds() {
        return this.intervalSeconds;
    }

    /** @return override list, or {@code null} when the style colours should be kept */
    public List<Integer> getColorsOverride() {
        return this.colorsOverride;
    }

    /** @return override list, an empty list to clear fade colours, or {@code null} to keep */
    public List<Integer> getFadeOverride() {
        return this.fadeOverride;
    }

    public Boolean getTrailOverride() {
        return this.trailOverride;
    }

    public Boolean getFlickerOverride() {
        return this.flickerOverride;
    }

    public Double getScaleOverride() {
        return this.scaleOverride;
    }

    public boolean isSilent() {
        return this.silent;
    }
}
