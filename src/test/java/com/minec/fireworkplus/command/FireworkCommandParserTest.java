package com.minec.fireworkplus.command;

import com.minec.fireworkplus.config.PluginSettings;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Test;

import java.util.Arrays;
import java.util.logging.Logger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class FireworkCommandParserTest {

    private static final Logger LOGGER = Logger.getLogger("firework-parser-test");

    @Test
    public void defaultsFromPlayerPutTheBurstAboveThem() {
        LaunchRequest request = parse(new String[]{"star"}, player(), settings());
        assertEquals(10.0D, request.getX(), 1.0E-9D);
        assertEquals(82.0D, request.getY(), 1.0E-9D);
        assertEquals(-5.0D, request.getZ(), 1.0E-9D);
        assertEquals("world", request.getWorldName());
        assertEquals(2.0D, request.getCountdownSeconds(), 1.0E-9D);
        assertEquals(1, request.getCount());
        assertEquals(0.35D, request.getIntervalSeconds(), 1.0E-9D);
        assertNull(request.getColorsOverride());
        assertNull(request.getFadeOverride());
        assertNull(request.getTrailOverride());
        assertNull(request.getFlickerOverride());
        assertNull(request.getScaleOverride());
    }

    @Test
    public void positionalCoordinatesDelayAndCount() {
        LaunchRequest request = parse(new String[]{"creeper", "100", "64.5", "200", "3", "5"}, player(), settings());
        assertEquals(100.0D, request.getX(), 1.0E-9D);
        assertEquals(64.5D, request.getY(), 1.0E-9D);
        assertEquals(200.0D, request.getZ(), 1.0E-9D);
        assertEquals(3.0D, request.getCountdownSeconds(), 1.0E-9D);
        assertEquals(5, request.getCount());
    }

    @Test
    public void relativeCoordinatesAndNumbers() {
        LaunchRequest request = parse(new String[]{"heart", "~", "~10", "~-2", "1.5", "2"}, player(), settings());
        assertEquals(10.0D, request.getX(), 1.0E-9D);
        assertEquals(74.0D, request.getY(), 1.0E-9D);
        assertEquals(-7.0D, request.getZ(), 1.0E-9D);
        assertEquals(1.5D, request.getCountdownSeconds(), 1.0E-9D);
        assertEquals(2, request.getCount());
    }

    @Test
    public void oneOrTwoNumbersWithoutCoordinatesAreDelayAndCount() {
        LaunchRequest request = parse(new String[]{"star", "2", "3"}, player(), settings());
        assertEquals(10.0D, request.getX(), 1.0E-9D);
        assertEquals(82.0D, request.getY(), 1.0E-9D);
        assertEquals(-5.0D, request.getZ(), 1.0E-9D);
        assertEquals(2.0D, request.getCountdownSeconds(), 1.0E-9D);
        assertEquals(3, request.getCount());
    }

    @Test
    public void namedOptionsCoverColorsFadeFlagsScaleAndSilent() {
        LaunchRequest request = parse(new String[]{
                "star", "--pos", "1", "2", "3", "--delay", "4", "--count", "2",
                "--colors", "red,#00FF00", "--fade", "white", "--trail", "--flicker",
                "--scale", "1.2", "--interval", "0.5", "--silent"
        }, player(), settings());
        assertEquals(1.0D, request.getX(), 1.0E-9D);
        assertEquals(2.0D, request.getY(), 1.0E-9D);
        assertEquals(3.0D, request.getZ(), 1.0E-9D);
        assertEquals(4.0D, request.getCountdownSeconds(), 1.0E-9D);
        assertEquals(2, request.getCount());
        assertEquals(0.5D, request.getIntervalSeconds(), 1.0E-9D);
        assertEquals(Arrays.asList(Integer.valueOf(0xFF5555), Integer.valueOf(0x00FF00)),
                request.getColorsOverride());
        assertEquals(Arrays.asList(Integer.valueOf(0xFFFFFF)), request.getFadeOverride());
        assertEquals(Boolean.TRUE, request.getTrailOverride());
        assertEquals(Boolean.TRUE, request.getFlickerOverride());
        assertEquals(1.2D, request.getScaleOverride().doubleValue(), 1.0E-9D);
        assertTrue(request.isSilent());
    }

    @Test
    public void posOptionCanBeFollowedByDelayAndCount() {
        LaunchRequest request = parse(new String[]{"star", "--pos", "0", "80", "0", "2", "3"}, player(), settings());
        assertEquals(0.0D, request.getX(), 1.0E-9D);
        assertEquals(80.0D, request.getY(), 1.0E-9D);
        assertEquals(0.0D, request.getZ(), 1.0E-9D);
        assertEquals(2.0D, request.getCountdownSeconds(), 1.0E-9D);
        assertEquals(3, request.getCount());
    }

    @Test
    public void fadeNoneClearsFadeColors() {
        LaunchRequest request = parse(new String[]{"star", "0", "80", "0", "--fade", "none"}, player(), settings());
        assertNotNull(request.getFadeOverride());
        assertTrue(request.getFadeOverride().isEmpty());
        assertNull(request.getColorsOverride());
    }

    @Test
    public void rainbowExpandsToTwelveColors() {
        LaunchRequest request = parse(new String[]{"star", "0", "80", "0", "--colors", "rainbow"}, player(), settings());
        assertEquals(12, request.getColorsOverride().size());
    }

    @Test
    public void negativeNumbersStayPositional() {
        LaunchRequest request = parse(new String[]{"star", "-10", "64", "-5"}, player(), settings());
        assertEquals(-10.0D, request.getX(), 1.0E-9D);
        assertEquals(64.0D, request.getY(), 1.0E-9D);
        assertEquals(-5.0D, request.getZ(), 1.0E-9D);
        assertEquals(0.0D, request.getCountdownSeconds(), 1.0E-9D);
    }

    @Test
    public void consoleNeedsExplicitCoordinatesAndWorld() {
        assertFails(new String[]{"star"}, null, settings());
        assertFails(new String[]{"star", "--pos", "0", "80", "0"}, null, settings());

        LaunchRequest request = parse(new String[]{"star", "0", "80", "0", "--world", "world"}, null, settings());
        assertEquals("world", request.getWorldName());
        assertEquals(80.0D, request.getY(), 1.0E-9D);
    }

    @Test
    public void invalidOptionsAndDuplicatesAreRejected() {
        assertFails(new String[]{"star", "--bogus"}, player(), settings());
        assertFails(new String[]{"star", "--pos", "1", "2"}, player(), settings());
        assertFails(new String[]{"star", "0", "80", "0", "2", "--delay", "3"}, player(), settings());
        assertFails(new String[]{"star", "--pos", "1", "2", "3", "4", "5", "6"}, player(), settings());
    }

    @Test
    public void limitsApplyToCountAndTotalDuration() {
        YamlConfiguration countConfig = new YamlConfiguration();
        countConfig.set("settings.max-count", 2);
        assertFails(new String[]{"star", "0", "80", "0", "0", "3"}, player(),
                PluginSettings.load(countConfig, LOGGER));

        YamlConfiguration totalConfig = new YamlConfiguration();
        totalConfig.set("settings.max-total-seconds", 2.0D);
        assertFails(new String[]{"star", "0", "80", "0", "0", "3", "--interval", "1"}, player(),
                PluginSettings.load(totalConfig, LOGGER));
    }

    private static LaunchRequest parse(String[] args, SourcePosition source, PluginSettings settings) {
        try {
            return FireworkCommandParser.parse(args, source, settings);
        } catch (ParseException ex) {
            throw new AssertionError("unexpected parse failure: " + ex.getMessage(), ex);
        }
    }

    private static void assertFails(String[] args, SourcePosition source, PluginSettings settings) {
        try {
            FireworkCommandParser.parse(args, source, settings);
            fail("expected ParseException for " + Arrays.toString(args));
        } catch (ParseException expected) {
            assertNotNull(expected.getMessage());
        }
    }

    private static SourcePosition player() {
        return new SourcePosition("world", 10.0D, 64.0D, -5.0D);
    }

    private static PluginSettings settings() {
        return PluginSettings.load(new YamlConfiguration(), LOGGER);
    }
}
