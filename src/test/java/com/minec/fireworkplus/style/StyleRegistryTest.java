package com.minec.fireworkplus.style;

import org.junit.Before;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public class StyleRegistryTest {

    private StyleRegistry registry;

    @Before
    public void setUp() {
        this.registry = new StyleRegistry(24);
        for (FireworkStyle style : BuiltInStyles.create()) {
            this.registry.register(style);
        }
    }

    @Test
    public void builtInsContainAllFiveVanillaShapes() {
        assertEquals(17, this.registry.size());
        for (String id : Arrays.asList("small_ball", "large_ball", "star", "creeper", "burst")) {
            assertNotNull(id, this.registry.find(id));
            assertTrue(id, this.registry.find(id).isBuiltIn());
        }
    }

    @Test
    public void aliasesResolveIncludingChinese() {
        assertSame(this.registry.find("creeper"), this.registry.find("苦力怕"));
        assertSame(this.registry.find("heart"), this.registry.find("爱心"));
        assertNull(this.registry.find("no_such_style"));
    }

    @Test
    public void compositeStyleIsFlattened() throws Exception {
        FireworkStyle composite = this.registry.resolve("star+burst", new Random(1L));
        assertEquals(2, composite.getLayers().size());
        assertEquals(ShapeType.STAR, composite.getLayers().get(0).getShape());
        assertEquals(ShapeType.BURST, composite.getLayers().get(1).getShape());
        assertFalse(composite.isBuiltIn());
    }

    @Test
    public void compositeRejectsTooManyLayers() {
        StyleRegistry tiny = new StyleRegistry(1);
        for (FireworkStyle style : BuiltInStyles.create()) {
            tiny.register(style);
        }
        try {
            tiny.resolve("star+burst", new Random(1L));
            fail("expected StyleException");
        } catch (StyleException expected) {
            assertTrue(expected.getMessage().contains("爆炸层数"));
        }
    }

    @Test(expected = StyleException.class)
    public void unknownStyleIsRejected() throws Exception {
        this.registry.resolve("not_a_style", new Random(1L));
    }

    @Test
    public void randomResolvesToARegisteredStyle() throws Exception {
        FireworkStyle style = this.registry.resolve("random", new Random(5L));
        assertNotNull(style);
        assertNotNull(this.registry.find(style.getId()));
    }

    @Test
    public void overridesApplyToEveryLayer() {
        FireworkStyle style = this.registry.find("heart").withOverrides(
                Collections.singletonList(Integer.valueOf(0x123456)),
                Collections.<Integer>emptyList(), Boolean.TRUE, Boolean.TRUE, Double.valueOf(1.5D));
        for (BurstLayer layer : style.getLayers()) {
            assertEquals(Collections.singletonList(Integer.valueOf(0x123456)), layer.getColors());
            assertTrue(layer.getFadeColors().isEmpty());
            assertTrue(layer.isTrail());
            assertTrue(layer.isFlicker());
            assertEquals(1.5D, layer.getScale(), 1.0E-9D);
        }
    }
}
