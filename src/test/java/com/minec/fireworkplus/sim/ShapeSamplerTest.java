package com.minec.fireworkplus.sim;

import com.minec.fireworkplus.style.BurstLayer;
import com.minec.fireworkplus.style.ShapeType;
import com.minec.fireworkplus.util.Vec3;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ShapeSamplerTest {

    private static final List<Integer> RED = Collections.singletonList(Integer.valueOf(0xFF0000));

    private static BurstLayer layer(ShapeType type) {
        return BurstLayer.builder(type).colors(RED).build();
    }

    @Test
    public void vanillaParticleCountsMatch1201() {
        assertEquals(98, sample(layer(ShapeType.SMALL_BALL)).size());
        assertEquals(386, sample(layer(ShapeType.LARGE_BALL)).size());
        assertEquals(121, sample(layer(ShapeType.STAR)).size());
        assertEquals(265, sample(layer(ShapeType.CREEPER)).size());
        assertEquals(70, sample(layer(ShapeType.BURST)).size());
    }

    @Test
    public void vanillaShapesRespectScale() {
        List<Vec3> star = ShapeSampler.sampleVelocities(
                BurstLayer.builder(ShapeType.STAR).colors(RED).scale(2.0D).build(),
                0.0D, 0.0D, 0.0D, new Random(1L));
        assertEquals(0.0D, star.get(0).x, 1.0E-9D);
        assertEquals(1.0D, star.get(0).y, 1.0E-9D);
        assertEquals(0.0D, star.get(0).z, 1.0E-9D);

        List<Vec3> creeper = sample(layer(ShapeType.CREEPER));
        assertEquals(0.0D, creeper.get(0).x, 1.0E-9D);
        assertEquals(0.1D, creeper.get(0).y, 1.0E-9D);
        assertEquals(0.0D, creeper.get(0).z, 1.0E-9D);
    }

    @Test
    public void customVectorsAreScaledAndOrdered() {
        BurstLayer custom = BurstLayer.builder(ShapeType.CUSTOM)
                .colors(RED)
                .speed(0.5D).scale(2.0D).jitter(0.0D)
                .vectors(Arrays.asList(new Vec3(0.0D, 1.0D, 0.0D), new Vec3(1.0D, 0.0D, 0.0D)))
                .build();
        List<Vec3> velocities = ShapeSampler.sampleVelocities(custom, 0.0D, 0.0D, 0.0D, new Random(2L));
        assertEquals(2, velocities.size());
        assertEquals(1.0D, velocities.get(0).y, 1.0E-9D);
        assertEquals(1.0D, velocities.get(1).x, 1.0E-9D);
    }

    @Test
    public void snowflakeHasOffsetBranches() {
        BurstLayer snowflake = BurstLayer.builder(ShapeType.SNOWFLAKE)
                .colors(RED).count(84).speed(0.5D).jitter(0.0D).build();
        List<Vec3> values = ShapeSampler.sampleVelocities(snowflake, 0.0D, 0.0D, 0.0D, new Random(3L));
        assertEquals(132, values.size());
        int branchPoints = 0;
        for (Vec3 value : values) {
            double angle = Math.atan2(value.y, value.x);
            double nearest = Math.round(angle / (Math.PI / 3.0D)) * (Math.PI / 3.0D);
            if (Math.abs(angle - nearest) > 0.02D) {
                ++branchPoints;
            }
        }
        assertTrue("snowflake branches must not lie on the six main arms", branchPoints > 0);
    }

    @Test
    public void tiltRotatesTheRingPlane() {
        BurstLayer ring = BurstLayer.builder(ShapeType.RING)
                .colors(RED).count(4).speed(1.0D).scale(1.0D).jitter(0.0D)
                .plane("xz").tiltDegrees(90.0D).build();
        List<Vec3> values = ShapeSampler.sampleVelocities(ring, 0.0D, 0.0D, 0.0D, new Random(4L));
        for (Vec3 value : values) {
            assertEquals(0.0D, value.z, 1.0E-9D);
        }
        assertEquals(1.0D, values.get(0).x, 1.0E-9D);
        assertEquals(-1.0D, values.get(1).y, 1.0E-9D);
    }

    @Test
    public void burstShapeUsesRocketVelocity() {
        List<Vec3> values = ShapeSampler.sampleVelocities(
                layer(ShapeType.BURST), 2.0D, 1.0D, 0.0D, new Random(5L));
        double averageX = 0.0D;
        double averageY = 0.0D;
        for (Vec3 value : values) {
            averageX += value.x;
            averageY += value.y;
        }
        averageX /= values.size();
        averageY /= values.size();
        assertTrue(averageX > 0.5D);
        assertTrue(averageY > 0.4D);
    }

    private static List<Vec3> sample(BurstLayer layer) {
        return ShapeSampler.sampleVelocities(layer, 0.0D, 0.0D, 0.0D, new Random(7L));
    }
}
