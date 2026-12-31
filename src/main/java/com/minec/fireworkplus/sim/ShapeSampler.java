package com.minec.fireworkplus.sim;

import com.minec.fireworkplus.style.BurstLayer;
import com.minec.fireworkplus.style.ShapeType;
import com.minec.fireworkplus.util.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Generates initial spark velocities for every burst shape.
 *
 * <p>The five vanilla shapes are a direct port of the Java Edition 1.20.1
 * {@code FireworkParticles.Starter} methods. In particular the star and creeper
 * coordinate tables and the ball loop's interior skip are preserved verbatim so
 * that particle counts and silhouettes match vanilla.</p>
 */
public final class ShapeSampler {

    private static final double[][] STAR_POINTS = new double[][]{
            {0.0D, 1.0D},
            {0.3455D, 0.309D},
            {0.9511D, 0.309D},
            {0.3795918367346939D, -0.12653061224489795D},
            {0.6122448979591837D, -0.8040816326530612D},
            {0.0D, -0.35918367346938773D}
    };

    private static final double[][] CREEPER_POINTS = new double[][]{
            {0.0D, 0.2D}, {0.2D, 0.2D}, {0.2D, 0.6D}, {0.6D, 0.6D},
            {0.6D, 0.2D}, {0.2D, 0.2D}, {0.2D, 0.0D}, {0.4D, 0.0D},
            {0.4D, -0.6D}, {0.2D, -0.6D}, {0.2D, -0.4D}, {0.0D, -0.4D}
    };

    private static final int[][] CUBE_EDGES = new int[][]{
            {0, 1}, {1, 3}, {3, 2}, {2, 0},
            {4, 5}, {5, 7}, {7, 6}, {6, 4},
            {0, 4}, {1, 5}, {2, 6}, {3, 7}
    };

    private ShapeSampler() {
    }

    /**
     * Returns the initial spark velocities for one explosion layer. The burst
     * shape uses the rocket's current delta movement exactly like vanilla.
     */
    public static List<Vec3> sampleVelocities(BurstLayer layer, double rocketVx, double rocketVy, double rocketVz,
                                              Random random) {
        List<Vec3> result;
        switch (layer.getShape()) {
            case SMALL_BALL:
                result = ball(0.25D, 2, random);
                break;
            case LARGE_BALL:
                result = ball(0.5D, 4, random);
                break;
            case STAR:
                result = shaped(0.5D, STAR_POINTS, random, false);
                break;
            case CREEPER:
                result = shaped(0.5D, CREEPER_POINTS, random, true);
                break;
            case BURST:
                result = burst(rocketVx, rocketVy, rocketVz, random);
                break;
            default:
                result = procedural(layer, random);
                break;
        }
        return scale(result, layer.getScale());
    }

    private static List<Vec3> scale(List<Vec3> input, double scale) {
        if (scale == 1.0D) {
            return input;
        }
        List<Vec3> output = new ArrayList<Vec3>(input.size());
        for (Vec3 vec : input) {
            output.add(vec.multiply(scale));
        }
        return output;
    }

    /**
     * Verbatim port of {@code Starter.createParticleBall}.
     */
    private static List<Vec3> ball(double speed, int n, Random random) {
        List<Vec3> result = new ArrayList<Vec3>();
        for (int i = -n; i <= n; ++i) {
            for (int j = -n; j <= n; ++j) {
                for (int k = -n; k <= n; ++k) {
                    double d5 = (double) j + (random.nextDouble() - random.nextDouble()) * 0.5D;
                    double d6 = (double) i + (random.nextDouble() - random.nextDouble()) * 0.5D;
                    double d7 = (double) k + (random.nextDouble() - random.nextDouble()) * 0.5D;
                    double d8 = Math.sqrt(d5 * d5 + d6 * d6 + d7 * d7) / speed
                            + random.nextGaussian() * 0.05D;
                    result.add(new Vec3(d5 / d8, d6 / d8, d7 / d8));
                    if (i == -n || i == n || j == -n || j == n) {
                        continue;
                    }
                    k += n * 2 - 1;
                }
            }
        }
        return result;
    }

    /**
     * Verbatim port of {@code Starter.createParticleShape}.
     */
    private static List<Vec3> shaped(double speed, double[][] points, Random random, boolean tight) {
        List<Vec3> result = new ArrayList<Vec3>();
        double x0 = points[0][0];
        double y0 = points[0][1];
        result.add(new Vec3(x0 * speed, y0 * speed, 0.0D));

        float startAngle = random.nextFloat() * (float) Math.PI;
        double angleStep = tight ? 0.034D : 0.34D;
        for (int copy = 0; copy < 3; ++copy) {
            double angle = (double) startAngle + (double) ((float) copy * (float) Math.PI) * angleStep;
            double fromX = x0;
            double fromY = y0;
            for (int p = 1; p < points.length; ++p) {
                double toX = points[p][0];
                double toY = points[p][1];
                for (double t = 0.25D; t <= 1.0D; t += 0.25D) {
                    double vx = lerp(t, fromX, toX) * speed;
                    double vy = lerp(t, fromY, toY) * speed;
                    double vz = vx * Math.sin(angle);
                    vx *= Math.cos(angle);
                    for (double sign = -1.0D; sign <= 1.0D; sign += 2.0D) {
                        result.add(new Vec3(vx * sign, vy, vz * sign));
                    }
                }
                fromX = toX;
                fromY = toY;
            }
        }
        return result;
    }

    /**
     * Verbatim port of {@code Starter.createParticleBurst}.
     */
    private static List<Vec3> burst(double rocketVx, double rocketVy, double rocketVz, Random random) {
        List<Vec3> result = new ArrayList<Vec3>(70);
        double jitterX = random.nextGaussian() * 0.05D;
        double jitterZ = random.nextGaussian() * 0.05D;
        for (int i = 0; i < 70; ++i) {
            double vx = rocketVx * 0.5D + random.nextGaussian() * 0.15D + jitterX;
            double vz = rocketVz * 0.5D + random.nextGaussian() * 0.15D + jitterZ;
            double vy = rocketVy * 0.5D + random.nextDouble() * 0.5D;
            result.add(new Vec3(vx, vy, vz));
        }
        return result;
    }

    private static List<Vec3> procedural(BurstLayer layer, Random random) {
        List<Vec3> base = new ArrayList<Vec3>();
        int count = layer.getCount();
        switch (layer.getShape()) {
            case RING:
                for (int i = 0; i < count; ++i) {
                    double angle = 2.0D * Math.PI * (double) i / (double) count;
                    base.add(new Vec3(Math.cos(angle), Math.sin(angle), 0.0D));
                }
                break;
            case HEART:
                for (int i = 0; i < count; ++i) {
                    double t = 2.0D * Math.PI * ((double) i + 0.5D) / (double) count;
                    double x = 16.0D * Math.pow(Math.sin(t), 3.0D);
                    double y = 13.0D * Math.cos(t) - 5.0D * Math.cos(2.0D * t)
                            - 2.0D * Math.cos(3.0D * t) - Math.cos(4.0D * t);
                    // Centre the heart vertically and normalise it to a unit-ish shape.
                    base.add(new Vec3(x / 17.0D, (y + 2.5D) / 17.0D, 0.0D));
                }
                break;
            case STAR5:
                addStar5(base, count);
                break;
            case SPHERE:
                addSphere(base, count);
                break;
            case CUBE:
                addCube(base, count);
                break;
            case SPIRAL:
                addSpiral(base, count);
                break;
            case SNOWFLAKE:
                addSnowflake(base, count);
                break;
            case PALM:
                addPalm(base, count);
                break;
            case CUSTOM:
                base.addAll(layer.getCustomVectors());
                break;
            default:
                throw new IllegalArgumentException("不支持的形状: " + layer.getShape());
        }

        List<Vec3> result = new ArrayList<Vec3>(base.size());
        double yaw = Math.toRadians(layer.getYawDegrees());
        double tilt = Math.toRadians(layer.getTiltDegrees());
        boolean usesPlane = layer.getShape() == ShapeType.RING
                || layer.getShape() == ShapeType.HEART
                || layer.getShape() == ShapeType.STAR5
                || layer.getShape() == ShapeType.SNOWFLAKE;
        for (Vec3 raw : base) {
            Vec3 vec = usesPlane ? applyPlane(raw, layer.getPlane()) : raw;
            vec = vec.rotateY(yaw).rotateX(tilt);
            double factor = 1.0D + random.nextGaussian() * layer.getJitter();
            if (factor < 0.05D) {
                factor = 0.05D;
            } else if (factor > 2.0D) {
                factor = 2.0D;
            }
            // The scale factor is applied once by sampleVelocities() for every
            // shape, so procedural shapes only apply their base speed here.
            double power = layer.getSpeed() * factor;
            result.add(vec.multiply(power));
        }
        return result;
    }

    private static Vec3 applyPlane(Vec3 raw, String plane) {
        if ("xz".equals(plane)) {
            return new Vec3(raw.x, 0.0D, raw.y);
        }
        if ("yz".equals(plane)) {
            return new Vec3(0.0D, raw.x, raw.y);
        }
        return new Vec3(raw.x, raw.y, 0.0D);
    }

    private static void addStar5(List<Vec3> out, int count) {
        double[][] vertices = new double[10][2];
        for (int k = 0; k < 10; ++k) {
            double angle = Math.PI * 0.5D + (double) k * Math.PI / 5.0D;
            double radius = (k & 1) == 0 ? 1.0D : 0.42D;
            vertices[k][0] = Math.cos(angle) * radius;
            vertices[k][1] = Math.sin(angle) * radius;
        }
        int segments = Math.max(1, count / 10);
        for (int k = 0; k < 10; ++k) {
            double[] from = vertices[k];
            double[] to = vertices[(k + 1) % 10];
            for (int s = 0; s < segments; ++s) {
                double t = (double) s / (double) segments;
                out.add(new Vec3(lerp(t, from[0], to[0]), lerp(t, from[1], to[1]), 0.0D));
            }
        }
    }

    private static void addSphere(List<Vec3> out, int count) {
        double goldenAngle = Math.PI * (3.0D - Math.sqrt(5.0D));
        for (int i = 0; i < count; ++i) {
            double y = 1.0D - 2.0D * ((double) i + 0.5D) / (double) count;
            double radius = Math.sqrt(Math.max(0.0D, 1.0D - y * y));
            double angle = goldenAngle * (double) i;
            out.add(new Vec3(Math.cos(angle) * radius, y, Math.sin(angle) * radius));
        }
    }

    private static void addCube(List<Vec3> out, int count) {
        int[][] corners = new int[][]{
                {-1, -1, -1}, {1, -1, -1}, {1, -1, 1}, {-1, -1, 1},
                {-1, 1, -1}, {1, 1, -1}, {1, 1, 1}, {-1, 1, 1}
        };
        int perEdge = Math.max(1, count / CUBE_EDGES.length);
        for (int[] edge : CUBE_EDGES) {
            int[] a = corners[edge[0]];
            int[] b = corners[edge[1]];
            for (int s = 0; s < perEdge; ++s) {
                double t = (double) s / (double) perEdge;
                out.add(new Vec3(lerp(t, a[0], b[0]), lerp(t, a[1], b[1]), lerp(t, a[2], b[2])));
            }
        }
    }

    private static void addSpiral(List<Vec3> out, int count) {
        for (int i = 0; i < count; ++i) {
            double t = (double) i / (double) count;
            int arm = i & 1;
            double angle = t * Math.PI * 4.0D + (double) arm * Math.PI;
            double radius = 0.12D + 0.88D * t;
            double y = (t - 0.5D) * 0.28D;
            out.add(new Vec3(Math.cos(angle) * radius, y, Math.sin(angle) * radius));
        }
    }

    private static void addSnowflake(List<Vec3> out, int count) {
        int arms = 6;
        int perArm = Math.max(6, count / arms);
        for (int arm = 0; arm < arms; ++arm) {
            double angle = (double) arm * Math.PI / 3.0D;
            for (int s = 0; s < perArm; ++s) {
                double radius = (double) s / (double) (perArm - 1);
                out.add(polar(angle, radius));
            }
            for (double branchRadius : new double[]{0.35D, 0.65D}) {
                for (int sign = -1; sign <= 1; sign += 2) {
                    double branchAngle = angle + (double) sign * Math.PI / 3.0D;
                    Vec3 branchStart = polar(angle, branchRadius);
                    Vec3 branchDirection = polar(branchAngle, 1.0D);
                    for (int b = 1; b <= 2; ++b) {
                        double length = (double) b * 0.13D;
                        out.add(new Vec3(branchStart.x + branchDirection.x * length,
                                branchStart.y + branchDirection.y * length, 0.0D));
                    }
                }
            }
        }
    }

    private static void addPalm(List<Vec3> out, int count) {
        int arms = 7;
        int perArm = Math.max(4, count / arms);
        for (int arm = 0; arm < arms; ++arm) {
            double azimuth = 2.0D * Math.PI * (double) arm / (double) arms;
            for (int j = 0; j < perArm; ++j) {
                double t = (double) (j + 1) / (double) perArm;
                double elevation = Math.toRadians(80.0D - 55.0D * t);
                double radial = (0.55D + 0.45D * t) * Math.cos(elevation);
                out.add(new Vec3(Math.cos(azimuth) * radial, Math.sin(elevation),
                        Math.sin(azimuth) * radial));
            }
        }
    }

    private static Vec3 polar(double angle, double radius) {
        return new Vec3(Math.cos(angle) * radius, Math.sin(angle) * radius, 0.0D);
    }

    private static double lerp(double t, double a, double b) {
        return a + (b - a) * t;
    }
}
