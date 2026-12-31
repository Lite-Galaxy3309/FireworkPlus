package com.minec.fireworkplus.sim;

import com.minec.fireworkplus.config.PluginSettings;
import com.minec.fireworkplus.style.BurstLayer;
import com.minec.fireworkplus.style.FireworkStyle;
import com.minec.fireworkplus.util.ColorUtil;
import com.minec.fireworkplus.util.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Pure Java firework simulation. Every tick it advances rockets, fires burst
 * layers, moves sparks, and emits abstract particle/sound events through a
 * {@link RenderSink}. No Bukkit class is referenced here, which makes the
 * motion and shape behaviour directly unit-testable.
 */
public final class FireworkSimulation {

    private static final double ROCKET_HORIZONTAL_GROWTH = 1.15D;
    private static final double ROCKET_UPWARD_ACCELERATION = 0.04D;
    private static final double ROCKET_INITIAL_UPWARD_SPEED = 0.05D;
    private static final double ROCKET_INITIAL_HORIZONTAL_SPREAD = 0.002297D;
    private static final int FLASH_COUNT = 8;
    private static final double FLASH_SPREAD = 0.08D;
    private static final double FLASH_SPEED = 0.25D;

    private final PluginSettings settings;
    private final RenderSink sink;
    private final Random random;
    private final List<PendingFirework> pending = new ArrayList<PendingFirework>();
    private final List<Rocket> rockets = new ArrayList<Rocket>();
    private final List<Burst> bursts = new ArrayList<Burst>();
    private final List<SparkParticle> particles = new ArrayList<SparkParticle>();
    private long currentTick;
    private int scheduledFireworks;
    private int droppedLayers;

    public FireworkSimulation(PluginSettings settings, RenderSink sink, Random random) {
        this.settings = settings;
        this.sink = sink;
        this.random = random;
    }

    /**
     * Schedules {@code count} single-particle rockets. {@code delayTicks} is
     * the wait before the first launch; following launches are spaced by
     * {@code intervalTicks}. Every rocket then climbs for the configured
     * flight duration before exploding at the exact target coordinate.
     */
    public void schedule(int worldId, FireworkStyle style, double x, double y, double z,
                         int count, int delayTicks, int intervalTicks, int rocketFlightTicks,
                         boolean silent) throws CapacityException {
        if (style == null || style.getLayers().isEmpty()) {
            throw new IllegalArgumentException("样式至少需要一个爆炸层");
        }
        if (count < 1) {
            throw new IllegalArgumentException("次数必须大于 0");
        }
        if (this.scheduledFireworks + count > this.settings.getMaxScheduledFireworks()) {
            throw new CapacityException("当前正在进行的烟花过多，请稍后再试");
        }

        for (int i = 0; i < count; ++i) {
            long delay = (long) delayTicks + (long) i * (long) intervalTicks;
            long launchTick = this.currentTick + delay;
            int flight = 0;
            if (this.settings.isRocketEnabled() && rocketFlightTicks > 0) {
                flight = rocketFlightTicks;
            }
            long burstTick = launchTick + (flight > 0 ? (long) flight - 1L : 0L);
            double initialVx = 0.0D;
            double initialVz = 0.0D;
            double startX = x;
            double startY = y;
            double startZ = z;
            double initialVy = 0.0D;
            if (flight > 0) {
                initialVx = this.triangle(ROCKET_INITIAL_HORIZONTAL_SPREAD);
                initialVz = this.triangle(ROCKET_INITIAL_HORIZONTAL_SPREAD);
                initialVy = ROCKET_INITIAL_UPWARD_SPEED;
                startX = x - initialVx * horizontalDriftSum(flight);
                startY = y - verticalRise(flight);
                startZ = z - initialVz * horizontalDriftSum(flight);
            }
            this.pending.add(new PendingFirework(
                    worldId, style, x, y, z, startX, startY, startZ,
                    initialVx, initialVy, initialVz,
                    launchTick, burstTick, flight, silent));
        }
        this.scheduledFireworks += count;
    }

    private double triangle(double spread) {
        return (this.random.nextDouble() - this.random.nextDouble()) * spread;
    }

    /**
     * Sum of the rocket's horizontal multipliers over {@code ticks} moves.
     */
    static double horizontalDriftSum(int ticks) {
        double sum = 0.0D;
        double multiplier = 1.0D;
        for (int i = 0; i < ticks; ++i) {
            multiplier *= ROCKET_HORIZONTAL_GROWTH;
            sum += multiplier;
        }
        return sum;
    }

    /**
     * Total upward distance travelled by the 1.20.1 rocket during
     * {@code ticks} collision-free moves.
     */
    static double verticalRise(int ticks) {
        return ROCKET_INITIAL_UPWARD_SPEED * (double) ticks
                + ROCKET_UPWARD_ACCELERATION * (double) ticks * (double) (ticks + 1) / 2.0D;
    }

    public void tick() {
        this.launchPendingRockets();

        List<Burst> newBursts = new ArrayList<Burst>();
        this.tickRockets(newBursts);
        List<SparkParticle> newParticles = new ArrayList<SparkParticle>();
        this.tickBursts(newBursts, newParticles);
        this.tickParticles(newParticles);

        ++this.currentTick;
    }

    private void launchPendingRockets() {
        if (this.pending.isEmpty()) {
            return;
        }
        Iterator<PendingFirework> iterator = this.pending.iterator();
        while (iterator.hasNext()) {
            PendingFirework plan = iterator.next();
            if (plan.launchTick > this.currentTick) {
                continue;
            }
            Rocket rocket = new Rocket(plan);
            this.rockets.add(rocket);
            if (plan.flightTicks > 0 && !plan.silent) {
                this.sink.launchSound(plan.worldId, plan.startX, plan.startY, plan.startZ);
            }
            iterator.remove();
        }
    }

    private void tickRockets(List<Burst> newBursts) {
        if (this.rockets.isEmpty()) {
            return;
        }
        Iterator<Rocket> iterator = this.rockets.iterator();
        while (iterator.hasNext()) {
            Rocket rocket = iterator.next();
            if (rocket.ticksLeft <= 0) {
                // Immediate burst without a visible rocket (countdown = 0).
                newBursts.add(new Burst(rocket.worldId, rocket.style,
                        rocket.targetX, rocket.targetY, rocket.targetZ,
                        0.0D, 0.0D, 0.0D, rocket.silent));
                iterator.remove();
                continue;
            }

            rocket.vx *= ROCKET_HORIZONTAL_GROWTH;
            rocket.vz *= ROCKET_HORIZONTAL_GROWTH;
            rocket.vy += ROCKET_UPWARD_ACCELERATION;
            rocket.x += rocket.vx;
            rocket.y += rocket.vy;
            rocket.z += rocket.vz;
            --rocket.ticksLeft;
            if (rocket.ticksLeft <= 0) {
                rocket.x = rocket.targetX;
                rocket.y = rocket.targetY;
                rocket.z = rocket.targetZ;
            }

            // Vanilla emits one white FIREWORK spark every tick with this
            // velocity while the rocket is flying.
            this.sink.spark(rocket.worldId, rocket.x, rocket.y, rocket.z,
                    this.random.nextGaussian() * 0.05D,
                    -rocket.vy * 0.5D,
                    this.random.nextGaussian() * 0.05D);

            if (rocket.ticksLeft <= 0) {
                newBursts.add(new Burst(rocket.worldId, rocket.style,
                        rocket.x, rocket.y, rocket.z,
                        rocket.vx, rocket.vy, rocket.vz, rocket.silent));
                iterator.remove();
            }
        }
    }

    private void tickBursts(List<Burst> newBursts, List<SparkParticle> newParticles) {
        if (newBursts.isEmpty() && this.bursts.isEmpty()) {
            return;
        }
        this.bursts.addAll(newBursts);
        Iterator<Burst> iterator = this.bursts.iterator();
        while (iterator.hasNext()) {
            Burst burst = iterator.next();
            ++burst.age;

            while (burst.nextLayer < burst.layers.size()
                    && burst.layerOffsets[burst.nextLayer] <= burst.age) {
                this.fireLayer(burst, burst.layers.get(burst.nextLayer), newParticles);
                ++burst.nextLayer;
            }
            if (burst.age == 0 && !burst.blastPlayed) {
                if (!burst.silent) {
                    this.sink.blastSound(burst.worldId, burst.x, burst.y, burst.z, burst.largeBlast);
                }
                burst.blastPlayed = true;
            }
            if (burst.anyFlicker && !burst.twinklePlayed && burst.age == burst.twinkleTick) {
                if (!burst.silent) {
                    this.sink.twinkleSound(burst.worldId, burst.x, burst.y, burst.z);
                }
                burst.twinklePlayed = true;
            }
            if (burst.nextLayer >= burst.layers.size()
                    && (!burst.anyFlicker || burst.age >= burst.twinkleTick)) {
                iterator.remove();
                --this.scheduledFireworks;
            }
        }
    }

    private void fireLayer(Burst burst, BurstLayer layer, List<SparkParticle> newParticles) {
        List<Vec3> velocities = ShapeSampler.sampleVelocities(
                layer, burst.rocketVx, burst.rocketVy, burst.rocketVz, this.random);
        if (this.particles.size() + newParticles.size() + velocities.size()
                > this.settings.getMaxActiveParticles()) {
            ++this.droppedLayers;
            return;
        }
        if (this.settings.isFlashEnabled()) {
            this.sink.crit(burst.worldId, burst.x, burst.y, burst.z, FLASH_COUNT, FLASH_SPREAD, FLASH_SPEED);
        }

        List<Integer> colors = layer.effectiveColors();
        List<Integer> fadeColors = layer.getFadeColors();
        for (Vec3 velocity : velocities) {
            int color = colors.get(this.random.nextInt(colors.size())).intValue();
            boolean hasFade = !fadeColors.isEmpty();
            int fade = hasFade ? fadeColors.get(this.random.nextInt(fadeColors.size())).intValue() : 0;
            int lifetime = layer.getLifetimeBase() + this.random.nextInt(12);
            newParticles.add(new SparkParticle(
                    burst.worldId, burst.x, burst.y, burst.z, velocity.x, velocity.y, velocity.z,
                    ColorUtil.red(color), ColorUtil.green(color), ColorUtil.blue(color),
                    ColorUtil.red(fade), ColorUtil.green(fade), ColorUtil.blue(fade), hasFade,
                    layer.getGravity(), lifetime, layer.isTrail(), layer.isFlicker(), false, 0));
        }
    }

    private void tickParticles(List<SparkParticle> newParticles) {
        if (this.particles.isEmpty() && newParticles.isEmpty()) {
            return;
        }
        List<SparkParticle> trailChildren = new ArrayList<SparkParticle>();
        Iterator<SparkParticle> iterator = this.particles.iterator();
        while (iterator.hasNext()) {
            SparkParticle particle = iterator.next();
            if (!particle.tick()) {
                iterator.remove();
                continue;
            }
            this.send(particle);
            if (particle.isExpiredStationaryTrail()) {
                iterator.remove();
                continue;
            }
            if (particle.shouldSpawnTrailChild()
                    && this.particles.size() + newParticles.size() + trailChildren.size()
                    < this.settings.getMaxActiveParticles()) {
                trailChildren.add(particle.makeTrailChild());
            }
        }

        this.sendNew(newParticles);
        this.sendNew(trailChildren);
        this.particles.addAll(newParticles);
        this.particles.addAll(trailChildren);
    }

    private void send(SparkParticle particle) {
        if (particle.isVisibleByFlicker() && particle.shouldSendNetwork()) {
            this.sink.redstone(particle.worldId, particle.x, particle.y, particle.z,
                    particle.red(), particle.green(), particle.blue());
        }
    }

    private void sendNew(List<SparkParticle> particlesToSend) {
        for (SparkParticle particle : particlesToSend) {
            this.send(particle);
        }
    }

    public boolean canSchedule(int count) {
        return this.scheduledFireworks + count <= this.settings.getMaxScheduledFireworks();
    }

    public void cancelAll() {
        this.pending.clear();
        this.rockets.clear();
        this.bursts.clear();
        this.particles.clear();
        this.scheduledFireworks = 0;
    }

    public long getCurrentTick() {
        return this.currentTick;
    }

    public int getScheduledFireworkCount() {
        return this.scheduledFireworks;
    }

    public int getActiveParticleCount() {
        return this.particles.size();
    }

    public int getPendingCount() {
        return this.pending.size();
    }

    public int getRocketCount() {
        return this.rockets.size();
    }

    public int getBurstCount() {
        return this.bursts.size();
    }

    public int getDroppedLayers() {
        return this.droppedLayers;
    }
}
