package com.minec.fireworkplus.util;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;

public class ColorUtilTest {

    @Test
    public void parsesNamedHexAndShortHex() {
        assertEquals(0xFF5555, ColorUtil.parseColor("red"));
        assertEquals(0xFFAA00, ColorUtil.parseColor("#FFAA00"));
        assertEquals(0xFFAA00, ColorUtil.parseColor("0xFFAA00"));
        assertEquals(0xFF0000, ColorUtil.parseColor("#F00"));
        assertEquals(0x1E1B1B, ColorUtil.parseColor("1E1B1B"));
    }

    @Test
    public void parsesPaletteAndExpandsRainbow() {
        assertEquals(Arrays.asList(Integer.valueOf(0xFF5555), Integer.valueOf(0xFFAA00)),
                ColorUtil.parsePalette(Arrays.asList("red", "#FFAA00")));
        assertEquals(13, ColorUtil.parsePalette(Arrays.asList("red", "rainbow")).size());
        assertEquals(12, ColorUtil.RAINBOW.size());
    }

    @Test(expected = IllegalArgumentException.class)
    public void rejectsUnknownColor() {
        ColorUtil.parseColor("definitely_not_a_color");
    }

    @Test
    public void formatsUpperHex() {
        assertEquals("#1E1B1B", ColorUtil.toHex(0x1E1B1B));
    }

    @Test
    public void chineseColorAliasesWork() {
        assertEquals(0xFF5555, ColorUtil.parseColor("红"));
        assertEquals(0xFFFFFF, ColorUtil.parseColor("白色"));
        assertEquals(0xFFAA00, ColorUtil.parseColor("金色"));
        assertEquals(13, ColorUtil.parsePalette(Arrays.asList("红", "彩虹")).size());
    }
}
