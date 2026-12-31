package com.minec.fireworkplus.config;

import com.minec.fireworkplus.style.FireworkStyle;
import com.minec.fireworkplus.style.ShapeType;
import com.minec.fireworkplus.style.StyleRegistry;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Test;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.logging.Level;
import java.util.logging.Logger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class StyleLoaderTest {

    private static final Logger LOGGER = Logger.getLogger("firework-style-test");

    static {
        LOGGER.setLevel(Level.OFF);
    }

    @Test
    public void defaultConfigLoadsAuroraAndAllBuiltIns() throws Exception {
        InputStream input = StyleLoaderTest.class.getResourceAsStream("/config.yml");
        assertNotNull("config.yml must be on the test classpath", input);
        YamlConfiguration config;
        try {
            config = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(input, StandardCharsets.UTF_8));
        } finally {
            input.close();
        }
        PluginSettings settings = PluginSettings.load(config, LOGGER);
        StyleRegistry registry = StyleLoader.load(config, settings, LOGGER);

        assertEquals(18, registry.size());
        FireworkStyle aurora = registry.find("aurora");
        assertNotNull(aurora);
        assertFalse(aurora.isBuiltIn());
        assertEquals(2, aurora.getLayers().size());
        assertEquals(ShapeType.RING, aurora.getLayers().get(0).getShape());
        assertEquals(ShapeType.SPIRAL, aurora.getLayers().get(1).getShape());
        assertTrue(aurora.getLayers().get(0).isTrail());
        assertTrue(aurora.getLayers().get(1).isFlicker());
    }

    @Test
    public void invalidStyleIsSkippedWhileValidOneLoads() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString(
                "styles:\n"
                        + "  good:\n"
                        + "    layers:\n"
                        + "      - shape: custom\n"
                        + "        speed: 0.5\n"
                        + "        vectors: [[0,1,0]]\n"
                        + "        colors: [red]\n"
                        + "  bad:\n"
                        + "    layers:\n"
                        + "      - shape: nope\n");
        StyleRegistry registry = StyleLoader.load(config, PluginSettings.load(config, LOGGER), LOGGER);
        assertNotNull(registry.find("good"));
        assertNull(registry.find("bad"));
        assertEquals(18, registry.size());
    }

    @Test
    public void configStyleCanOverrideBuiltIn() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString(
                "styles:\n"
                        + "  star:\n"
                        + "    layers:\n"
                        + "      - shape: ring\n"
                        + "        colors: [red]\n");
        StyleRegistry registry = StyleLoader.load(config, PluginSettings.load(config, LOGGER), LOGGER);
        FireworkStyle star = registry.find("star");
        assertNotNull(star);
        assertEquals(ShapeType.RING, star.getLayers().get(0).getShape());
        assertFalse(star.isBuiltIn());
        assertEquals(17, registry.size());
    }

    @Test
    public void settingsHonourConfiguredValues() {
        YamlConfiguration config = new YamlConfiguration();
        config.set("settings.default-target-height", 5.0D);
        config.set("settings.default-countdown", 3.5D);
        config.set("settings.max-count", 7);
        config.set("settings.rocket-flight-ticks", 5);
        PluginSettings settings = PluginSettings.load(config, LOGGER);
        assertEquals(5.0D, settings.getDefaultTargetHeight(), 1.0E-9D);
        assertEquals(3.5D, settings.getDefaultCountdown(), 1.0E-9D);
        assertEquals(7, settings.getMaxCount());
        assertEquals(5, settings.getRocketFlightTicks());
    }
}
