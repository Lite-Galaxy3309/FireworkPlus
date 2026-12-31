package com.minec.fireworkplus.config;

import com.minec.fireworkplus.util.ColorUtil;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.logging.Logger;

/**
 * Validated runtime settings loaded from config.yml.
 */
public final class PluginSettings {

    private final double defaultCountdown;
    private final double defaultCountdownWithPosition;
    private final double defaultTargetHeight;
    private final int defaultCount;
    private final double defaultInterval;
    private final int maxCount;
    private final double maxCountdownSeconds;
    private final double maxIntervalSeconds;
    private final double maxTotalSeconds;
    private final int maxLayers;
    private final int maxActiveParticles;
    private final int maxScheduledFireworks;
    private final double particleViewDistance;
    private final double soundViewDistance;
    private final boolean rocketEnabled;
    private final int rocketFlightTicks;
    private final boolean flashEnabled;
    private final List<Integer> defaultColors;
    private final List<Integer> defaultFadeColors;

    private PluginSettings(double defaultCountdown, double defaultCountdownWithPosition, double defaultTargetHeight,
                           int defaultCount, double defaultInterval, int maxCount, double maxCountdownSeconds,
                           double maxIntervalSeconds, double maxTotalSeconds, int maxLayers, int maxActiveParticles,
                           int maxScheduledFireworks, double particleViewDistance, double soundViewDistance,
                           boolean rocketEnabled, int rocketFlightTicks, boolean flashEnabled,
                           List<Integer> defaultColors, List<Integer> defaultFadeColors) {
        this.defaultCountdown = defaultCountdown;
        this.defaultCountdownWithPosition = defaultCountdownWithPosition;
        this.defaultTargetHeight = defaultTargetHeight;
        this.defaultCount = defaultCount;
        this.defaultInterval = defaultInterval;
        this.maxCount = maxCount;
        this.maxCountdownSeconds = maxCountdownSeconds;
        this.maxIntervalSeconds = maxIntervalSeconds;
        this.maxTotalSeconds = maxTotalSeconds;
        this.maxLayers = maxLayers;
        this.maxActiveParticles = maxActiveParticles;
        this.maxScheduledFireworks = maxScheduledFireworks;
        this.particleViewDistance = particleViewDistance;
        this.soundViewDistance = soundViewDistance;
        this.rocketEnabled = rocketEnabled;
        this.rocketFlightTicks = rocketFlightTicks;
        this.flashEnabled = flashEnabled;
        this.defaultColors = Collections.unmodifiableList(new ArrayList<Integer>(defaultColors));
        this.defaultFadeColors = Collections.unmodifiableList(new ArrayList<Integer>(defaultFadeColors));
    }

    public static PluginSettings load(FileConfiguration config, Logger logger) {
        String root = "settings.";
        int maxCount = (int) readDouble(config, root + "max-count", 32.0D, 1.0D, 1000.0D);
        double maxCountdown = readDouble(config, root + "max-countdown-seconds", 120.0D, 0.0D, 86400.0D);
        double maxInterval = readDouble(config, root + "max-interval-seconds", 10.0D, 0.0D, 3600.0D);
        double maxTotal = readDouble(config, root + "max-total-seconds", 300.0D, 0.0D, 86400.0D);
        int defaultCount = (int) readDouble(config, root + "default-count", 1.0D, 1.0D, (double) maxCount);
        double defaultCountdown = readDouble(config, root + "default-countdown", 2.0D, 0.0D, maxCountdown);
        double defaultCountdownWithPosition = readDouble(config, root + "default-countdown-with-position",
                0.0D, 0.0D, maxCountdown);
        double defaultInterval = readDouble(config, root + "default-interval", 0.35D, 0.0D, maxInterval);

        List<Integer> defaultColors = readColors(config, root + "default-colors", ColorUtil.DEFAULT_PALETTE, logger);
        List<Integer> defaultFadeColors = readColors(config, root + "default-fade-colors",
                Collections.<Integer>emptyList(), logger);

        return new PluginSettings(
                defaultCountdown,
                defaultCountdownWithPosition,
                readDouble(config, root + "default-target-height", 18.0D, -64.0D, 512.0D),
                defaultCount,
                defaultInterval,
                maxCount,
                maxCountdown,
                maxInterval,
                maxTotal,
                (int) readDouble(config, root + "max-layers", 24.0D, 1.0D, 100.0D),
                (int) readDouble(config, root + "max-active-particles", 20000.0D, 100.0D, 200000.0D),
                (int) readDouble(config, root + "max-scheduled-fireworks", 96.0D, 1.0D, 5000.0D),
                readDouble(config, root + "particle-view-distance", 256.0D, 8.0D, 1024.0D),
                readDouble(config, root + "sound-view-distance", 320.0D, 16.0D, 2048.0D),
                config.getBoolean(root + "rocket-enabled", true),
                (int) readDouble(config, root + "rocket-flight-ticks", 24.0D, 0.0D, 200.0D),
                config.getBoolean(root + "flash-enabled", true),
                defaultColors,
                defaultFadeColors);
    }

    private static double readDouble(FileConfiguration config, String path, double fallback, double min, double max) {
        double value = config.getDouble(path, fallback);
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return fallback;
        }
        if (value < min) {
            return min;
        }
        if (value > max) {
            return max;
        }
        return value;
    }

    private static List<Integer> readColors(FileConfiguration config, String path, List<Integer> fallback,
                                            Logger logger) {
        List<String> tokens = config.getStringList(path);
        if (tokens.isEmpty()) {
            return fallback;
        }
        try {
            List<Integer> parsed = ColorUtil.parsePalette(tokens);
            if (!parsed.isEmpty()) {
                return parsed;
            }
        } catch (IllegalArgumentException ex) {
            if (logger != null) {
                logger.warning("配置项 " + path + " 有无效颜色（" + ex.getMessage() + "），已使用默认值");
            }
        }
        return fallback;
    }

    public double getDefaultCountdown() {
        return this.defaultCountdown;
    }

    public double getDefaultCountdownWithPosition() {
        return this.defaultCountdownWithPosition;
    }

    public double getDefaultTargetHeight() {
        return this.defaultTargetHeight;
    }

    public int getDefaultCount() {
        return this.defaultCount;
    }

    public double getDefaultInterval() {
        return this.defaultInterval;
    }

    public int getMaxCount() {
        return this.maxCount;
    }

    public double getMaxCountdownSeconds() {
        return this.maxCountdownSeconds;
    }

    public double getMaxIntervalSeconds() {
        return this.maxIntervalSeconds;
    }

    public double getMaxTotalSeconds() {
        return this.maxTotalSeconds;
    }

    public int getMaxLayers() {
        return this.maxLayers;
    }

    public int getMaxActiveParticles() {
        return this.maxActiveParticles;
    }

    public int getMaxScheduledFireworks() {
        return this.maxScheduledFireworks;
    }

    public double getParticleViewDistance() {
        return this.particleViewDistance;
    }

    public double getSoundViewDistance() {
        return this.soundViewDistance;
    }

    public boolean isRocketEnabled() {
        return this.rocketEnabled;
    }

    public int getRocketFlightTicks() {
        return this.rocketFlightTicks;
    }

    public boolean isFlashEnabled() {
        return this.flashEnabled;
    }

    public List<Integer> getDefaultColors() {
        return this.defaultColors;
    }

    public List<Integer> getDefaultFadeColors() {
        return this.defaultFadeColors;
    }
}
