package com.minec.fireworkplus.util;

/**
 * Small, allocation-light 3D vector used by the pure simulation layer.
 */
public final class Vec3 {

    public static final Vec3 ZERO = new Vec3(0.0D, 0.0D, 0.0D);

    public final double x;
    public final double y;
    public final double z;

    public Vec3(double x, double y, double z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public Vec3 add(Vec3 other) {
        return new Vec3(this.x + other.x, this.y + other.y, this.z + other.z);
    }

    public Vec3 multiply(double factor) {
        return new Vec3(this.x * factor, this.y * factor, this.z * factor);
    }

    public double lengthSquared() {
        return this.x * this.x + this.y * this.y + this.z * this.z;
    }

    public double length() {
        return Math.sqrt(this.lengthSquared());
    }

    public double distanceTo(Vec3 other) {
        double dx = this.x - other.x;
        double dy = this.y - other.y;
        double dz = this.z - other.z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }

    public boolean isFinite() {
        return !Double.isNaN(this.x) && !Double.isInfinite(this.x)
                && !Double.isNaN(this.y) && !Double.isInfinite(this.y)
                && !Double.isNaN(this.z) && !Double.isInfinite(this.z);
    }

    /**
     * Rotates this vector around the Y axis. The angle is in radians.
     */
    public Vec3 rotateY(double radians) {
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        return new Vec3(this.x * cos + this.z * sin, this.y, -this.x * sin + this.z * cos);
    }

    /**
     * Rotates this vector around the X axis. The angle is in radians.
     */
    public Vec3 rotateX(double radians) {
        double cos = Math.cos(radians);
        double sin = Math.sin(radians);
        return new Vec3(this.x, this.y * cos - this.z * sin, this.y * sin + this.z * cos);
    }

    @Override
    public String toString() {
        return "Vec3{x=" + this.x + ", y=" + this.y + ", z=" + this.z + '}';
    }
}
