package com.minec.fireworkplus.bukkit;

import com.minec.fireworkplus.config.PluginSettings;
import com.minec.fireworkplus.sim.RenderSink;
import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Bridges the pure simulation to the 1.12.2 server: packets for visual effects
 * and per-player sounds with the vanilla far/near selection.
 */
final class BukkitRenderSink implements RenderSink {

    private static final double FAR_SOUND_DISTANCE_SQUARED = 256.0D;

    private final WorldIds worldIds;
    private final NmsPacketSender packets;
    private final PluginSettings settings;
    private final Random soundRandom = new Random();
    private final double particleViewDistanceSquared;
    private final Map<Integer, List<Viewer>> viewersByWorld = new HashMap<Integer, List<Viewer>>();

    BukkitRenderSink(WorldIds worldIds, NmsPacketSender packets, PluginSettings settings) {
        this.worldIds = worldIds;
        this.packets = packets;
        this.settings = settings;
        double viewDistance = settings.getParticleViewDistance();
        this.particleViewDistanceSquared = viewDistance * viewDistance;
    }

    /**
     * Called once per server tick before the simulation ticks. Captures player
     * positions so every particle does not have to query Bukkit Location objects.
     */
    void beginTick() {
        this.viewersByWorld.clear();
    }

    private List<Viewer> viewers(int worldId) {
        Integer key = Integer.valueOf(worldId);
        List<Viewer> cached = this.viewersByWorld.get(key);
        if (cached != null) {
            return cached;
        }
        List<Viewer> viewers = new ArrayList<Viewer>();
        World world = this.worldIds.get(worldId);
        if (world != null) {
            for (Player player : world.getPlayers()) {
                Location location = player.getLocation();
                viewers.add(new Viewer(player, location.getX(), location.getY(), location.getZ()));
            }
        }
        this.viewersByWorld.put(key, viewers);
        return viewers;
    }

    @Override
    public void redstone(int worldId, double x, double y, double z, float red, float green, float blue) {
        this.packets.sendRedstone(this.viewers(worldId), x, y, z, red, green, blue,
                this.particleViewDistanceSquared);
    }

    @Override
    public void spark(int worldId, double x, double y, double z, double vx, double vy, double vz) {
        this.packets.sendSpark(this.viewers(worldId), x, y, z, vx, vy, vz,
                this.particleViewDistanceSquared);
    }

    @Override
    public void crit(int worldId, double x, double y, double z, int count, double spread, double speed) {
        this.packets.sendCrit(this.viewers(worldId), x, y, z, count, spread, speed,
                this.particleViewDistanceSquared);
    }

    @Override
    public void launchSound(int worldId, double x, double y, double z) {
        double radius = Math.min(48.0D, this.settings.getSoundViewDistance());
        this.playSound(worldId, x, y, z, radius, "entity.firework.launch", null, 3.0F, 1.0F);
    }

    @Override
    public void blastSound(int worldId, double x, double y, double z, boolean large) {
        double radius = Math.min(320.0D, this.settings.getSoundViewDistance());
        float pitch = 0.95F + this.soundRandom.nextFloat() * 0.1F;
        String near = large ? "entity.firework.large_blast" : "entity.firework.blast";
        String far = large ? "entity.firework.large_blast_far" : "entity.firework.blast_far";
        this.playSound(worldId, x, y, z, radius, near, far, 20.0F, pitch);
    }

    @Override
    public void twinkleSound(int worldId, double x, double y, double z) {
        double radius = Math.min(320.0D, this.settings.getSoundViewDistance());
        float pitch = 0.9F + this.soundRandom.nextFloat() * 0.15F;
        this.playSound(worldId, x, y, z, radius,
                "entity.firework.twinkle", "entity.firework.twinkle_far", 20.0F, pitch);
    }

    private void playSound(int worldId, double x, double y, double z, double radius,
                           String nearSound, String farSound, float volume, float pitch) {
        World world = this.worldIds.get(worldId);
        if (world == null) {
            return;
        }
        List<Viewer> listeners = this.viewers(worldId);
        if (listeners.isEmpty()) {
            return;
        }
        Location location = new Location(world, x, y, z);
        double radiusSquared = radius * radius;
        for (Viewer listener : listeners) {
            if (!listener.player.isOnline()) {
                continue;
            }
            double dx = listener.x - x;
            double dy = listener.y - y;
            double dz = listener.z - z;
            double distanceSquared = dx * dx + dy * dy + dz * dz;
            if (distanceSquared > radiusSquared) {
                continue;
            }
            String sound = nearSound;
            if (farSound != null && distanceSquared >= FAR_SOUND_DISTANCE_SQUARED) {
                sound = farSound;
            }
            listener.player.playSound(location, sound, SoundCategory.AMBIENT, volume, pitch);
        }
    }
}
