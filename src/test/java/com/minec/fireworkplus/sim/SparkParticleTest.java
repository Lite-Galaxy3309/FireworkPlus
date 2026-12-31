package com.minec.fireworkplus.sim;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class SparkParticleTest {

    @Test
    public void firstTickMatches1201Physics() {
        SparkParticle particle = new SparkParticle(1, 0.0D, 0.0D, 0.0D, 1.0D, 0.5D, 0.0D,
                1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, false,
                0.1D, 48, false, false, false, 0);
        assertTrue(particle.tick());
        assertEquals(1.0D, particle.x, 1.0E-9D);
        assertEquals(0.496D, particle.y, 1.0E-9D);
        assertEquals(0.0D, particle.z, 1.0E-9D);
        assertEquals(0.91D, particle.vx, 1.0E-9D);
        assertEquals(0.496D * 0.91D, particle.vy, 1.0E-9D);
        assertEquals(1, particle.age);
    }

    @Test
    public void particleDiesAtLifetime() {
        SparkParticle particle = new SparkParticle(1, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D,
                1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, false,
                0.1D, 48, false, false, false, 0);
        for (int i = 0; i < 47; ++i) {
            assertTrue(particle.tick());
        }
        assertFalse(particle.tick());
        assertEquals(48, particle.age);
    }

    @Test
    public void trailChildrenSpawnEveryOtherTickBeforeHalfLife() {
        SparkParticle particle = new SparkParticle(1, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D,
                1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, false,
                0.1D, 48, true, false, false, 0);
        assertTrue(particle.tick());
        assertFalse(particle.shouldSpawnTrailChild());
        assertTrue(particle.tick());
        assertTrue(particle.shouldSpawnTrailChild());

        SparkParticle child = particle.makeTrailChild();
        assertEquals(24, child.age);
        assertEquals(24, child.birthAge);
        assertTrue(child.staticTrail);
        assertTrue(child.shouldSendNetwork());
        assertTrue(child.tick());
        assertFalse(child.shouldSendNetwork());
        for (int i = 0; i < 7; ++i) {
            assertTrue(child.tick());
        }
        assertEquals(32, child.age);
        assertTrue(child.shouldSendNetwork());
        assertTrue(child.isExpiredStationaryTrail());
    }

    @Test
    public void fadeInterpolatesByTwentyPercentPerTickAfterHalfLife() {
        SparkParticle particle = new SparkParticle(1, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D,
                1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, true,
                0.1D, 48, false, false, false, 0);
        for (int i = 0; i < 24; ++i) {
            assertTrue(particle.tick());
        }
        assertEquals(1.0F, particle.red(), 1.0E-6F);
        assertTrue(particle.tick());
        assertEquals(0.8F, particle.red(), 1.0E-6F);
    }

    @Test
    public void flickerHidesEveryOtherThird() {
        SparkParticle particle = new SparkParticle(1, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D, 0.0D,
                1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, false,
                0.1D, 48, false, true, false, 0);
        for (int i = 0; i < 16; ++i) {
            assertTrue(particle.tick());
        }
        assertFalse(particle.isVisibleByFlicker());
        assertTrue(particle.tick());
        assertFalse(particle.isVisibleByFlicker());
        assertTrue(particle.tick());
        assertTrue(particle.isVisibleByFlicker());
    }
}
