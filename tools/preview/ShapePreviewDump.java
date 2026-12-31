package com.minec.fireworkplus.preview;

import com.minec.fireworkplus.style.BurstLayer;
import com.minec.fireworkplus.style.BuiltInStyles;
import com.minec.fireworkplus.style.FireworkStyle;
import com.minec.fireworkplus.style.ShapeType;
import com.minec.fireworkplus.sim.ShapeSampler;
import com.minec.fireworkplus.util.ColorUtil;
import com.minec.fireworkplus.util.Vec3;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

/**
 * Dumps the exact velocities produced by ShapeSampler to JSON so a small
 * Python script can draw visual verification sheets.
 *
 * <p>Run with the built classes on the classpath:
 * {@code ShapePreviewDump output.json 20240501 12}.</p>
 */
public final class ShapePreviewDump {

    private ShapePreviewDump() {
    }

    public static void main(String[] args) throws Exception {
        File output = new File(args.length > 0 ? args[0] : "shapes.json");
        long seed = args.length > 1 ? Long.parseLong(args[1]) : 20240501L;
        int age = args.length > 2 ? Integer.parseInt(args[2]) : 12;

        List<FireworkStyle> styles = BuiltInStyles.create();
        styles.add(auroraStyle());
        StringBuilder json = new StringBuilder(1 << 20);
        json.append("{\"age\":").append(age).append(",\"styles\":[");
        for (int styleIndex = 0; styleIndex < styles.size(); ++styleIndex) {
            FireworkStyle style = styles.get(styleIndex);
            if (styleIndex > 0) {
                json.append(',');
            }
            json.append("{\"id\":\"").append(escape(style.getId())).append("\",\"points\":[");
            int[] offsets = layerOffsets(style);
            boolean firstPoint = true;
            for (int layerIndex = 0; layerIndex < style.getLayers().size(); ++layerIndex) {
                BurstLayer layer = style.getLayers().get(layerIndex);
                int layerAge = age - offsets[layerIndex];
                if (layerAge < 0) {
                    continue;
                }

                // Vanilla star/creeper shapes are randomly rotated around Y.
                // Pick a preview RNG whose first nextFloat() is close to 0/PI,
                // so the first copy is face-on in the front view. This makes
                // the pattern readable; the in-game orientation stays random.
                Random random = new Random(seed + (long) styleIndex * 7919L + layerIndex);
                if (layer.getShape() == ShapeType.STAR || layer.getShape() == ShapeType.CREEPER) {
                    random = new Random(faceOnSeed(seed + (long) styleIndex * 7919L + layerIndex));
                } else if (layer.getShape() == ShapeType.BURST) {
                    random = new Random(seed + (long) styleIndex * 7919L + layerIndex);
                }

                List<Vec3> velocities = ShapeSampler.sampleVelocities(layer, 0.0D, 0.0D, 0.0D, random);
                List<Integer> colors = layer.effectiveColors();
                for (int i = 0; i < velocities.size(); ++i) {
                    Vec3 v = velocities.get(i);
                    double[] position = simulate(v, layer.getGravity(), layerAge);
                    int color = colors.get((i * 31 + layerIndex * 17) % colors.size()).intValue();
                    if (!firstPoint) {
                        json.append(',');
                    }
                    firstPoint = false;
                    json.append("{\"x\":").append(position[0])
                            .append(",\"y\":").append(position[1])
                            .append(",\"z\":").append(position[2])
                            .append(",\"r\":").append(ColorUtil.red(color))
                            .append(",\"g\":").append(ColorUtil.green(color))
                            .append(",\"b\":").append(ColorUtil.blue(color))
                            .append('}');
                }
            }
            json.append("]}");
        }
        json.append("]}");

        Writer writer = new OutputStreamWriter(new FileOutputStream(output), "UTF-8");
        try {
            writer.write(json.toString());
        } finally {
            writer.close();
        }
        System.out.println("Wrote " + output.getAbsolutePath() + " (" + styles.size() + " styles)");
    }

    private static int[] layerOffsets(FireworkStyle style) {
        int[] offsets = new int[style.getLayers().size()];
        offsets[0] = 0;
        for (int i = 1; i < offsets.length; ++i) {
            offsets[i] = offsets[i - 1] + 2 + style.getLayers().get(i).getDelayTicks();
        }
        return offsets;
    }

    /**
     * The shipped config.yml example style, mirrored here so the visual
     * catalogue covers all 18 styles a stock installation exposes.
     */
    private static FireworkStyle auroraStyle() {
        BurstLayer ring = BurstLayer.builder(ShapeType.RING)
                .count(80).speed(0.55D).plane("xy")
                .colors(Arrays.asList(
                        ColorUtil.parseColor("#00FFD1"),
                        ColorUtil.parseColor("#00C2FF"),
                        ColorUtil.parseColor("#7A7CFF")))
                .fadeColors(Arrays.asList(ColorUtil.parseColor("#FFFFFF")))
                .trail(true).flicker(true).build();
        BurstLayer spiral = BurstLayer.builder(ShapeType.SPIRAL)
                .count(100).speed(0.5D).yawDegrees(35.0D)
                .colors(Arrays.asList(
                        ColorUtil.parseColor("#B388FF"),
                        ColorUtil.parseColor("#00E5FF"),
                        ColorUtil.parseColor("#FFFFFF")))
                .fadeColors(Arrays.asList(ColorUtil.parseColor("#FFFFFF")))
                .trail(true).flicker(true).build();
        return new FireworkStyle("aurora", "&b极光",
                "config.yml 中的自定义样式：倾斜圆环 + 紫蓝螺旋",
                Arrays.asList(ring, spiral), Arrays.asList("极光"), false);
    }

    private static long faceOnSeed(long base) {
        long bestSeed = base;
        double best = Double.MAX_VALUE;
        for (long s = 0; s < 200000L; ++s) {
            double angle = (double) new Random(base + s).nextFloat() * Math.PI;
            double score = Math.abs(Math.sin(angle));
            if (score < best) {
                best = score;
                bestSeed = base + s;
            }
        }
        return bestSeed;
    }

    private static double[] simulate(Vec3 velocity, double gravity, int ticks) {
        double x = 0.0D;
        double y = 0.0D;
        double z = 0.0D;
        double vx = velocity.x;
        double vy = velocity.y;
        double vz = velocity.z;
        for (int t = 0; t < ticks; ++t) {
            vy -= 0.04D * gravity;
            x += vx;
            y += vy;
            z += vz;
            vx *= 0.91D;
            vy *= 0.91D;
            vz *= 0.91D;
        }
        return new double[]{x, y, z};
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
