package com.minec.fireworkplus.style;

import com.minec.fireworkplus.util.ColorUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The built-in firework catalogue.
 *
 * <p>The five vanilla shapes deliberately use no trail, no flicker and no fade
 * colour by default, just like a newly crafted firework star. Any of them can
 * be changed from the command line or overridden in config.yml.</p>
 */
public final class BuiltInStyles {

    private static final List<Integer> RAINBOW = colors(
            "#FF4D4D", "#FF8C42", "#FFD93D", "#7CFC6B", "#4DD2FF", "#8A7CFF", "#FF7CE5");
    private static final List<Integer> GOLD = colors("#FFD24A", "#FFE9A8", "#FFB300", "#FFF8DC");
    private static final List<Integer> GREEN = colors("#2EFF6A", "#55FF55", "#00C853", "#B9FF66");
    private static final List<Integer> PINK = colors("#FF4D6D", "#FF7AA2", "#FFB3C6", "#FF2E63");
    private static final List<Integer> AQUA = colors("#00FFD1", "#00C2FF", "#7A7CFF", "#FFFFFF");
    private static final List<Integer> BLUE = colors("#5B8CFF", "#7A7CFF", "#00C2FF");
    private static final List<Integer> PURPLE = colors("#B388FF", "#7C4DFF", "#E040FB", "#FFFFFF");
    private static final List<Integer> SUNSET = colors("#FFD166", "#FF9F1C", "#FFE8A3", "#FF6B35");
    private static final List<Integer> ICE = colors("#FFFFFF", "#E0F7FF", "#B3E5FC", "#7FDBFF");
    private static final List<Integer> PLANET = colors("#F4C95D", "#F6D98B", "#E0A93B", "#FFF1C1");
    private static final List<Integer> SATURN_RING = colors("#D9F2FF", "#9AD9FF", "#FFFFFF", "#FFE6A7");
    private static final List<Integer> SATURN_INNER_RING = colors("#FFF1C1", "#FFE6A7", "#FFFFFF");
    private static final List<Integer> WHITE = Collections.singletonList(Integer.valueOf(0xFFFFFF));
    private static final List<Integer> MINT = colors("#7CFFCB", "#00E5A0", "#B8FFF0");

    private BuiltInStyles() {
    }

    public static List<FireworkStyle> create() {
        List<FireworkStyle> styles = new ArrayList<FireworkStyle>();

        // ---- Exact Java Edition 1.20.1 star shapes -------------------------
        styles.add(new FireworkStyle(
                "small_ball",
                "&e小球",
                "原版 1.20.1 小球形状（Explosion Type 0）",
                layers(
                        BurstLayer.builder(ShapeType.SMALL_BALL).colors(RAINBOW).build()
                ),
                aliases("small", "smallball", "小球"),
                true));

        styles.add(new FireworkStyle(
                "large_ball",
                "&e大球",
                "原版 1.20.1 大球形状（Explosion Type 1）",
                layers(
                        BurstLayer.builder(ShapeType.LARGE_BALL).colors(RAINBOW).build()
                ),
                aliases("large", "largeball", "big_ball", "大球"),
                true));

        styles.add(new FireworkStyle(
                "star",
                "&6星形",
                "原版 1.20.1 星形（Explosion Type 2）",
                layers(
                        BurstLayer.builder(ShapeType.STAR)
                                .colors(colors("#FFD24A", "#FFE9A8", "#FFFFFF"))
                                .build()
                ),
                aliases("vanilla_star", "星形"),
                true));

        styles.add(new FireworkStyle(
                "creeper",
                "&a苦力怕",
                "原版 1.20.1 苦力怕脸（Explosion Type 3）",
                layers(
                        BurstLayer.builder(ShapeType.CREEPER).colors(GREEN).build()
                ),
                aliases("苦力怕"),
                true));

        styles.add(new FireworkStyle(
                "burst",
                "&d爆裂",
                "原版 1.20.1 爆裂（Explosion Type 4）",
                layers(
                        BurstLayer.builder(ShapeType.BURST).colors(RAINBOW).build()
                ),
                aliases("爆裂"),
                true));

        // ---- Extended / custom shells --------------------------------------
        styles.add(new FireworkStyle(
                "heart",
                "&d爱心",
                "两个相互垂直的爱心，形成可多角度观看的立体心",
                layers(
                        BurstLayer.builder(ShapeType.HEART)
                                .colors(PINK).fadeColors(WHITE).trail(true).flicker(true)
                                .count(70).speed(0.55D).jitter(0.02D).plane("xy").build(),
                        BurstLayer.builder(ShapeType.HEART)
                                .colors(PINK).fadeColors(WHITE).trail(true).flicker(true)
                                .count(48).speed(0.55D).jitter(0.02D).plane("yz").build()
                ),
                aliases("爱心"),
                true));

        styles.add(new FireworkStyle(
                "ring",
                "&b圆环",
                "竖直圆环，带拖尾与闪烁",
                layers(
                        BurstLayer.builder(ShapeType.RING)
                                .colors(AQUA).fadeColors(WHITE).trail(true).flicker(true)
                                .count(80).speed(0.55D).plane("xy").build()
                ),
                aliases("圆环"),
                true));

        styles.add(new FireworkStyle(
                "double_ring",
                "&b双环",
                "两个相差 90 度的彩色圆环",
                layers(
                        BurstLayer.builder(ShapeType.RING)
                                .colors(BLUE).fadeColors(WHITE).trail(true).flicker(true)
                                .count(80).speed(0.55D).plane("xy").build(),
                        BurstLayer.builder(ShapeType.RING)
                                .colors(colors("#FFD24A", "#FF8C42", "#FFFFFF")).fadeColors(WHITE)
                                .trail(true).flicker(true).count(80).speed(0.55D).plane("yz").build()
                ),
                aliases("双环"),
                true));

        styles.add(new FireworkStyle(
                "globe",
                "&a地球",
                "球面均匀分布的彩色光点，带拖尾和闪烁",
                layers(
                        BurstLayer.builder(ShapeType.SPHERE)
                                .colors(RAINBOW).fadeColors(WHITE).trail(true).flicker(true)
                                .count(120).speed(0.55D).jitter(0.04D).build()
                ),
                aliases("sphere", "地球"),
                true));

        styles.add(new FireworkStyle(
                "peony",
                "&d牡丹",
                "无拖尾的密集球面烟花，颜色丰富",
                layers(
                        BurstLayer.builder(ShapeType.SPHERE)
                                .colors(RAINBOW).fadeColors(WHITE).trail(false).flicker(false)
                                .count(140).speed(0.58D).jitter(0.03D).build()
                ),
                aliases("牡丹"),
                true));

        styles.add(new FireworkStyle(
                "chrysanthemum",
                "&6菊花",
                "金色长拖尾，是高版本最具代表性的菊花弹",
                layers(
                        BurstLayer.builder(ShapeType.SPHERE)
                                .colors(GOLD).fadeColors(colors("#FFF3D6")).trail(true).flicker(false)
                                .count(130).speed(0.52D).jitter(0.04D).gravity(0.11D).build()
                ),
                aliases("chrys", "菊花"),
                true));

        styles.add(new FireworkStyle(
                "willow",
                "&e柳",
                "低速、高重力、长寿命，金色光点像柳枝一样下垂",
                layers(
                        BurstLayer.builder(ShapeType.SPHERE)
                                .colors(SUNSET).fadeColors(colors("#FF9F1C"))
                                .trail(true).flicker(true).count(110).speed(0.42D)
                                .jitter(0.03D).gravity(0.18D).lifetimeBase(64).build()
                ),
                aliases("柳"),
                true));

        styles.add(new FireworkStyle(
                "snowflake",
                "&b雪花",
                "六角雪花轮廓，冰蓝到白色",
                layers(
                        BurstLayer.builder(ShapeType.SNOWFLAKE)
                                .colors(ICE).fadeColors(colors("#7FDBFF"))
                                .trail(true).flicker(true).count(84).speed(0.5D)
                                .jitter(0.02D).plane("xy").build()
                ),
                aliases("雪花"),
                true));

        styles.add(new FireworkStyle(
                "cube",
                "&a立方体",
                "线框立方体，适合搭配多色",
                layers(
                        BurstLayer.builder(ShapeType.CUBE)
                                .colors(RAINBOW).fadeColors(WHITE).trail(true).flicker(false)
                                .count(96).speed(0.5D).jitter(0.02D).build()
                ),
                aliases("立方体"),
                true));

        styles.add(new FireworkStyle(
                "spiral",
                "&d螺旋",
                "双臂银河螺旋，带闪烁拖尾",
                layers(
                        BurstLayer.builder(ShapeType.SPIRAL)
                                .colors(PURPLE).fadeColors(WHITE).trail(true).flicker(true)
                                .count(100).speed(0.55D).jitter(0.02D).build()
                ),
                aliases("螺旋"),
                true));

        styles.add(new FireworkStyle(
                "palm",
                "&6棕榈",
                "七条向上张开、末端下垂的棕榈枝",
                layers(
                        BurstLayer.builder(ShapeType.PALM)
                                .colors(SUNSET).fadeColors(colors("#FF6B35"))
                                .trail(true).flicker(false).count(84).speed(0.48D)
                                .jitter(0.03D).gravity(0.14D).lifetimeBase(58).build()
                ),
                aliases("棕榈"),
                true));

        styles.add(new FireworkStyle(
                "saturn",
                "&e土星",
                "金色星球加两条明显倾斜的冰蓝/浅金环带",
                layers(
                        BurstLayer.builder(ShapeType.SPHERE)
                                .colors(PLANET).fadeColors(colors("#FFF1C1")).trail(false).flicker(false)
                                .count(90).speed(0.46D).jitter(0.025D).build(),
                        BurstLayer.builder(ShapeType.RING)
                                .colors(SATURN_RING).fadeColors(colors("#7FDBFF")).trail(true).flicker(true)
                                .count(88).speed(0.72D).jitter(0.02D).plane("xz").yawDegrees(18.0D)
                                .tiltDegrees(26.0D).build(),
                        BurstLayer.builder(ShapeType.RING)
                                .colors(SATURN_INNER_RING).fadeColors(colors("#FFFFFF")).trail(true).flicker(false)
                                .count(72).speed(0.58D).jitter(0.02D).plane("xz").yawDegrees(18.0D)
                                .tiltDegrees(26.0D).build()
                ),
                aliases("土星"),
                true));

        return styles;
    }

    private static List<BurstLayer> layers(BurstLayer... layers) {
        return Arrays.asList(layers);
    }

    private static List<String> aliases(String... aliases) {
        return Arrays.asList(aliases);
    }

    private static List<Integer> colors(String... hex) {
        List<Integer> result = new ArrayList<Integer>();
        for (String value : hex) {
            result.add(Integer.valueOf(ColorUtil.parseColor(value)));
        }
        return result;
    }
}
