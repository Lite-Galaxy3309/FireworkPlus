package com.minec.fireworkplus.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Parses and formats firework colours. Colours are stored as 0xRRGGBB integers,
 * exactly like vanilla firework explosion NBT.
 */
public final class ColorUtil {

    public static final int VANILLA_BLACK = 0x1E1B1B;

    private static final Map<String, Integer> NAMED = new HashMap<String, Integer>();

    /** A broad, pleasant palette used when a config style omits colours. */
    public static final List<Integer> DEFAULT_PALETTE = Collections.unmodifiableList(Arrays.asList(
            0xFF4D4D, 0xFF8C42, 0xFFD93D, 0x7CFC6B, 0x4DD2FF, 0x8A7CFF, 0xFF7CE5));

    public static final List<Integer> RAINBOW = Collections.unmodifiableList(Arrays.asList(
            0xFF0000, 0xFF7F00, 0xFFFF00, 0x7FFF00, 0x00FF00, 0x00FF7F,
            0x00FFFF, 0x007FFF, 0x0000FF, 0x7F00FF, 0xFF00FF, 0xFF007F));

    static {
        named("black", 0x000000);
        named("dark_blue", 0x0000AA);
        named("dark_green", 0x00AA00);
        named("dark_aqua", 0x00AAAA);
        named("dark_red", 0xAA0000);
        named("dark_purple", 0xAA00AA);
        named("gold", 0xFFAA00);
        named("gray", 0x808080);
        named("grey", 0x808080);
        named("dark_gray", 0x555555);
        named("dark_grey", 0x555555);
        named("blue", 0x5555FF);
        named("green", 0x55FF55);
        named("aqua", 0x55FFFF);
        named("cyan", 0x00FFFF);
        named("red", 0xFF5555);
        named("light_purple", 0xFF55FF);
        named("magenta", 0xFF55FF);
        named("yellow", 0xFFFF55);
        named("white", 0xFFFFFF);
        named("orange", 0xFF8000);
        named("pink", 0xFF69B4);
        named("lime", 0x7CFC00);
        named("purple", 0x800080);
        named("indigo", 0x4B0082);
        named("violet", 0xEE82EE);
        // Chinese aliases so the examples in /firework help work as written.
        named("红", 0xFF5555);
        named("红色", 0xFF5555);
        named("金", 0xFFAA00);
        named("金色", 0xFFAA00);
        named("青", 0x55FFFF);
        named("青色", 0x55FFFF);
        named("绿", 0x55FF55);
        named("绿色", 0x55FF55);
        named("蓝", 0x5555FF);
        named("蓝色", 0x5555FF);
        named("紫", 0xAA00AA);
        named("紫色", 0xAA00AA);
        named("白", 0xFFFFFF);
        named("白色", 0xFFFFFF);
        named("黄", 0xFFFF55);
        named("黄色", 0xFFFF55);
        named("橙", 0xFF8000);
        named("橙色", 0xFF8000);
        named("粉", 0xFF69B4);
        named("粉色", 0xFF69B4);
    }

    private ColorUtil() {
    }

    private static void named(String name, int rgb) {
        NAMED.put(name, rgb);
    }

    /**
     * Parses a named colour or a hex colour such as {@code #FFAA00} / {@code 0xFFAA00}.
     *
     * @throws IllegalArgumentException if the token is not a valid colour
     */
    public static int parseColor(String token) {
        if (token == null) {
            throw new IllegalArgumentException("颜色不能为空");
        }
        String value = token.trim();
        if (value.isEmpty()) {
            throw new IllegalArgumentException("颜色不能为空");
        }
        Integer named = NAMED.get(value.toLowerCase(Locale.ROOT));
        if (named != null) {
            return named.intValue();
        }
        String hex = value;
        if (hex.startsWith("#")) {
            hex = hex.substring(1);
        } else if (hex.startsWith("0x") || hex.startsWith("0X")) {
            hex = hex.substring(2);
        }
        if (hex.length() == 3) {
            StringBuilder expanded = new StringBuilder(6);
            for (int i = 0; i < 3; i++) {
                expanded.append(hex.charAt(i)).append(hex.charAt(i));
            }
            hex = expanded.toString();
        }
        if (hex.length() != 6) {
            throw new IllegalArgumentException("无效颜色: " + token);
        }
        try {
            return Integer.parseInt(hex, 16) & 0xFFFFFF;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("无效颜色: " + token);
        }
    }

    /**
     * Parses a list of colour tokens. The special token {@code rainbow} expands
     * to a twelve-colour spectrum.
     */
    public static List<Integer> parsePalette(List<String> tokens) {
        List<Integer> result = new ArrayList<Integer>();
        if (tokens == null) {
            return result;
        }
        for (String token : tokens) {
            if (token == null) {
                throw new IllegalArgumentException("颜色列表包含空值");
            }
            String trimmed = token.trim();
            if (trimmed.isEmpty()) {
                continue;
            }
            if ("rainbow".equalsIgnoreCase(trimmed) || "彩虹".equals(trimmed)) {
                result.addAll(RAINBOW);
            } else {
                result.add(Integer.valueOf(parseColor(trimmed)));
            }
        }
        return result;
    }

    public static float red(int rgb) {
        return (float) ((rgb >> 16) & 0xFF) / 255.0F;
    }

    public static float green(int rgb) {
        return (float) ((rgb >> 8) & 0xFF) / 255.0F;
    }

    public static float blue(int rgb) {
        return (float) (rgb & 0xFF) / 255.0F;
    }

    public static String toHex(int rgb) {
        return String.format("#%06X", Integer.valueOf(rgb & 0xFFFFFF));
    }
}
