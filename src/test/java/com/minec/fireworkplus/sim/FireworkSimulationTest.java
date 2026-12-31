package com.minec.fireworkplus.sim;

import com.minec.fireworkplus.config.PluginSettings;
import com.minec.fireworkplus.style.BurstLayer;
import com.minec.fireworkplus.style.FireworkStyle;
import com.minec.fireworkplus.style.ShapeType;
import com.minec.fireworkplus.util.Vec3;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.logging.Logger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class FireworkSimulationTest {

    private static final List<Integer> RED = Collections.singletonList(Integer.valueOf(0xFF0000));
    private static final List<Integer> WHITE = Collections.singletonList(Integer.valueOf(0xFFFFFF));

    @Test
    public void immediateBurstUsesCorrectWorldAndCount() throws Exception {
        RecordingSink sink = new RecordingSink();
        FireworkSimulation simulation = new FireworkSimulation(settings(), sink, new Random(1234L));
        simulation.schedule(7, smallBallStyle(), 0.0D, 80.0D, 0.0D, 1, 0, 0, 0, false);
        simulation.tick();

        assertEquals(98, sink.redstone.size());
        assertEquals(7, sink.redstone.get(0).worldId);
        assertEquals(1, sink.blasts.size());
        assertFalse(sink.blasts.get(0).large);
        assertEquals(1, sink.crits.size());
        assertEquals(0, sink.launches.size());
        assertEquals(0, sink.sparks.size());
        assertEquals(98, simulation.getActiveParticleCount());
        assertEquals(0, simulation.getScheduledFireworkCount());
    }

    @Test
    public void zeroCountdownStillFliesForTwentyFourTicks() throws Exception {
        RecordingSink sink = new RecordingSink();
        FireworkSimulation simulation = new FireworkSimulation(settings(), sink, new Random(33L));
        simulation.schedule(3, smallBallStyle(), 10.0D, 80.0D, 5.0D, 1, 0, 0, 24, false);

        for (int i = 0; i < 23; ++i) {
            simulation.tick();
        }
        assertEquals(0, sink.blasts.size());
        assertEquals(23, sink.sparks.size());
        assertEquals(1, sink.launches.size());
        assertTrue(simulation.getRocketCount() == 1);

        simulation.tick();
        assertEquals(1, sink.blasts.size());
        assertEquals(24, sink.sparks.size());
        assertEquals(10.0D, sink.blasts.get(0).x, 1.0E-6D);
        assertEquals(80.0D, sink.blasts.get(0).y, 1.0E-6D);
        assertEquals(5.0D, sink.blasts.get(0).z, 1.0E-6D);
        assertEquals(98, sink.redstone.size());
        assertEquals(98, simulation.getActiveParticleCount());
        assertEquals(0, simulation.getScheduledFireworkCount());
    }

    @Test
    public void countdownDelaysTheLaunchInsteadOfTheBurst() throws Exception {
        RecordingSink sink = new RecordingSink();
        FireworkSimulation simulation = new FireworkSimulation(settings(), sink, new Random(44L));
        simulation.schedule(1, smallBallStyle(), 0.0D, 80.0D, 0.0D, 1, 20, 0, 24, false);
        for (int i = 0; i < 20; ++i) {
            simulation.tick();
        }
        assertEquals(0, sink.launches.size());
        assertEquals(0, sink.sparks.size());
        assertEquals(0, sink.blasts.size());
        simulation.tick();
        assertEquals(1, sink.launches.size());
        assertEquals(1, sink.sparks.size());
        assertEquals(0, sink.blasts.size());
    }

    @Test
    public void layerSpacingFlickerTwinkleAndLargeBlast() throws Exception {
        RecordingSink sink = new RecordingSink();
        FireworkStyle style = style(
                custom(new Vec3(0.0D, 1.0D, 0.0D), false, false),
                custom(new Vec3(1.0D, 0.0D, 0.0D), false, true));
        FireworkSimulation simulation = new FireworkSimulation(settings(), sink, new Random(55L));
        simulation.schedule(5, style, 0.0D, 80.0D, 0.0D, 1, 0, 0, 0, false);

        for (int i = 0; i < 19; ++i) {
            simulation.tick();
        }
        assertEquals(1, sink.blasts.size());
        assertFalse(sink.blasts.get(0).large);
        assertEquals(0, sink.twinkles.size());
        assertEquals(1, simulation.getScheduledFireworkCount());

        simulation.tick();
        assertEquals(1, sink.twinkles.size());
        assertEquals(5, sink.twinkles.get(0).worldId);
        assertEquals(0, simulation.getScheduledFireworkCount());

        RecordingSink largeSink = new RecordingSink();
        FireworkSimulation largeSimulation = new FireworkSimulation(settings(), largeSink, new Random(56L));
        largeSimulation.schedule(1, style(
                BurstLayer.builder(ShapeType.LARGE_BALL).colors(RED).build()), 0.0D, 80.0D, 0.0D,
                1, 0, 0, 0, false);
        largeSimulation.tick();
        assertTrue(largeSink.blasts.get(0).large);
    }

    @Test
    public void trailSpawnsExtraLingeringSparks() throws Exception {
        RecordingSink sink = new RecordingSink();
        FireworkStyle style = style(custom(new Vec3(0.0D, 1.0D, 0.0D), true, false));
        FireworkSimulation simulation = new FireworkSimulation(settings(), sink, new Random(66L));
        simulation.schedule(1, style, 0.0D, 80.0D, 0.0D, 1, 0, 0, 0, false);
        simulation.tick();
        for (int i = 0; i < 20; ++i) {
            simulation.tick();
        }
        assertTrue("trail children should add sends beyond one per tick", sink.redstone.size() > 21);
        assertEquals(1, sink.blasts.size());
    }

    @Test
    public void capacityAndCancelAllAreSafe() throws Exception {
        YamlConfiguration config = new YamlConfiguration();
        config.set("settings.max-scheduled-fireworks", 1);
        PluginSettings limited = PluginSettings.load(config, Logger.getLogger("firework-test"));
        FireworkSimulation simulation = new FireworkSimulation(limited, new RecordingSink(), new Random(1L));
        try {
            simulation.schedule(1, smallBallStyle(), 0.0D, 80.0D, 0.0D, 2, 0, 0, 0, false);
            fail("expected CapacityException");
        } catch (CapacityException expected) {
            assertEquals(0, simulation.getScheduledFireworkCount());
        }

        RecordingSink sink = new RecordingSink();
        FireworkSimulation second = new FireworkSimulation(settings(), sink, new Random(2L));
        second.schedule(1, smallBallStyle(), 0.0D, 80.0D, 0.0D, 1, 0, 0, 24, false);
        second.tick();
        assertEquals(1, sink.sparks.size());
        second.cancelAll();
        second.tick();
        assertEquals(1, sink.sparks.size());
        assertEquals(0, second.getActiveParticleCount());
        assertEquals(0, second.getRocketCount());
        assertEquals(0, second.getScheduledFireworkCount());
    }

    private static PluginSettings settings() {
        return PluginSettings.load(new YamlConfiguration(), Logger.getLogger("firework-test"));
    }

    private static FireworkStyle smallBallStyle() {
        return style(BurstLayer.builder(ShapeType.SMALL_BALL).colors(RED).build());
    }

    private static BurstLayer custom(Vec3 vector, boolean trail, boolean flicker) {
        return BurstLayer.builder(ShapeType.CUSTOM)
                .colors(WHITE)
                .vectors(Collections.singletonList(vector))
                .speed(0.5D)
                .jitter(0.0D)
                .trail(trail)
                .flicker(flicker)
                .build();
    }

    private static FireworkStyle style(BurstLayer... layers) {
        return new FireworkStyle("test", "&eTest", "test style", Arrays.asList(layers),
                Collections.<String>emptyList(), false);
    }

    private static final class RecordingSink implements RenderSink {

        private final List<RedstoneEvent> redstone = new ArrayList<RedstoneEvent>();
        private final List<SparkEvent> sparks = new ArrayList<SparkEvent>();
        private final List<CritEvent> crits = new ArrayList<CritEvent>();
        private final List<SoundEvent> launches = new ArrayList<SoundEvent>();
        private final List<BlastEvent> blasts = new ArrayList<BlastEvent>();
        private final List<SoundEvent> twinkles = new ArrayList<SoundEvent>();

        @Override
        public void redstone(int worldId, double x, double y, double z, float red, float green, float blue) {
            this.redstone.add(new RedstoneEvent(worldId, x, y, z, red, green, blue));
        }

        @Override
        public void spark(int worldId, double x, double y, double z, double vx, double vy, double vz) {
            this.sparks.add(new SparkEvent(worldId, x, y, z, vx, vy, vz));
        }

        @Override
        public void crit(int worldId, double x, double y, double z, int count, double spread, double speed) {
            this.crits.add(new CritEvent(worldId, x, y, z, count));
        }

        @Override
        public void launchSound(int worldId, double x, double y, double z) {
            this.launches.add(new SoundEvent(worldId, x, y, z));
        }

        @Override
        public void blastSound(int worldId, double x, double y, double z, boolean large) {
            this.blasts.add(new BlastEvent(worldId, x, y, z, large));
        }

        @Override
        public void twinkleSound(int worldId, double x, double y, double z) {
            this.twinkles.add(new SoundEvent(worldId, x, y, z));
        }
    }

    private static final class RedstoneEvent {
        private final int worldId;
        private final double x;
        private final double y;
        private final double z;
        private final float red;
        private final float green;
        private final float blue;

        private RedstoneEvent(int worldId, double x, double y, double z, float red, float green, float blue) {
            this.worldId = worldId;
            this.x = x;
            this.y = y;
            this.z = z;
            this.red = red;
            this.green = green;
            this.blue = blue;
        }
    }

    private static final class SparkEvent {
        private final int worldId;
        private final double x;
        private final double y;
        private final double z;
        private final double vx;
        private final double vy;
        private final double vz;

        private SparkEvent(int worldId, double x, double y, double z, double vx, double vy, double vz) {
            this.worldId = worldId;
            this.x = x;
            this.y = y;
            this.z = z;
            this.vx = vx;
            this.vy = vy;
            this.vz = vz;
        }
    }

    private static final class CritEvent {
        private final int worldId;
        private final double x;
        private final double y;
        private final double z;
        private final int count;

        private CritEvent(int worldId, double x, double y, double z, int count) {
            this.worldId = worldId;
            this.x = x;
            this.y = y;
            this.z = z;
            this.count = count;
        }
    }

    private static final class SoundEvent {
        private final int worldId;
        private final double x;
        private final double y;
        private final double z;

        private SoundEvent(int worldId, double x, double y, double z) {
            this.worldId = worldId;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    private static final class BlastEvent {
        private final int worldId;
        private final double x;
        private final double y;
        private final double z;
        private final boolean large;

        private BlastEvent(int worldId, double x, double y, double z, boolean large) {
            this.worldId = worldId;
            this.x = x;
            this.y = y;
            this.z = z;
            this.large = large;
        }
    }
}
