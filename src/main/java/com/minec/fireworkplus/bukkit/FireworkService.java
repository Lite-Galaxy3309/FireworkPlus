package com.minec.fireworkplus.bukkit;

import com.minec.fireworkplus.FireworkPlusPlugin;
import com.minec.fireworkplus.command.LaunchRequest;
import com.minec.fireworkplus.config.PluginSettings;
import com.minec.fireworkplus.config.StyleLoader;
import com.minec.fireworkplus.sim.CapacityException;
import com.minec.fireworkplus.sim.FireworkSimulation;
import com.minec.fireworkplus.style.FireworkStyle;
import com.minec.fireworkplus.style.StyleException;
import com.minec.fireworkplus.style.StyleRegistry;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.logging.Level;

/**
 * Owns the ticking simulation, the reloadable style catalogue, and the NMS
 * output adapter.
 */
public final class FireworkService {

    private final FireworkPlusPlugin plugin;
    private final NmsPacketSender packets;
    private final WorldIds worldIds = new WorldIds();
    private final Random styleRandom = new Random();
    private final List<Countdown> countdowns = new ArrayList<Countdown>();
    private PluginSettings settings;
    private StyleRegistry styles;
    private BukkitRenderSink sink;
    private FireworkSimulation simulation;
    private int taskId = -1;

    public FireworkService(FireworkPlusPlugin plugin, NmsPacketSender packets,
                           PluginSettings settings, StyleRegistry styles) {
        this.plugin = plugin;
        this.packets = packets;
        this.settings = settings;
        this.styles = styles;
        this.rebuild();
        this.startTask();
    }

    private void rebuild() {
        this.sink = new BukkitRenderSink(this.worldIds, this.packets, this.settings);
        this.simulation = new FireworkSimulation(this.settings, this.sink, new Random());
    }

    private void startTask() {
        this.taskId = Bukkit.getScheduler().runTaskTimer(this.plugin, new Runnable() {
            @Override
            public void run() {
                FireworkService.this.tick();
            }
        }, 1L, 1L).getTaskId();
    }

    private void tick() {
        try {
            this.sink.beginTick();
            this.announceCountdowns();
            this.simulation.tick();
        } catch (Exception ex) {
            this.plugin.getLogger().log(Level.SEVERE, "烟花模拟出现异常（本 tick 已跳过）", ex);
        }
    }

    public FireworkStyle resolveStyle(String spec) throws StyleException {
        return this.styles.resolve(spec, this.styleRandom);
    }

    public void schedule(World world, FireworkStyle style, LaunchRequest request) throws CapacityException {
        FireworkStyle effective = style.withOverrides(
                request.getColorsOverride(),
                request.getFadeOverride(),
                request.getTrailOverride(),
                request.getFlickerOverride(),
                request.getScaleOverride());
        if (effective.getLayers().size() > this.settings.getMaxLayers()) {
            throw new CapacityException("爆炸层数超过上限 " + this.settings.getMaxLayers());
        }
        int delayTicks = (int) Math.round(request.getCountdownSeconds() * 20.0D);
        int intervalTicks = (int) Math.round(request.getIntervalSeconds() * 20.0D);
        this.simulation.schedule(
                this.worldIds.idFor(world),
                effective,
                request.getX(), request.getY(), request.getZ(),
                request.getCount(),
                delayTicks,
                intervalTicks,
                this.settings.getRocketFlightTicks(),
                request.isSilent());
        this.countdowns.add(new Countdown(
                this.simulation.getCurrentTick() + delayTicks, style.getDisplayName()));
    }

    /**
     * All online players see the countdown (ActionBar), regardless of which
     * world they are in or whether a player or command block started it.
     * The countdown is driven by simulation ticks so it stays in sync with the
     * actual launch even under lag.
     */
    private void announceCountdowns() {
        if (this.countdowns.isEmpty()) {
            return;
        }
        long now = this.simulation.getCurrentTick();
        Iterator<Countdown> iterator = this.countdowns.iterator();
        while (iterator.hasNext()) {
            Countdown countdown = iterator.next();
            long remainingTicks = countdown.launchTick - now;
            if (remainingTicks <= 0L) {
                this.broadcastActionBar("&a&l烟花发射！ &7" + countdown.displayName);
                iterator.remove();
                continue;
            }
            int seconds = (int) Math.ceil((double) remainingTicks / 20.0D);
            if (seconds != countdown.lastSeconds) {
                countdown.lastSeconds = seconds;
                this.broadcastActionBar("&e烟花将在 &f" + seconds + " &e秒后发射 &8| &7"
                        + countdown.displayName);
            }
        }
    }

    private void broadcastActionBar(String legacyText) {
        BaseComponent[] message = TextComponent.fromLegacyText(
                ChatColor.translateAlternateColorCodes('&', legacyText));
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.spigot().sendMessage(ChatMessageType.ACTION_BAR, message);
        }
    }

    public boolean canSchedule(int count) {
        return this.simulation.canSchedule(count);
    }

    /**
     * Reloads config.yml and swaps in a fresh simulation. In-flight fireworks
     * are stopped so a broken new setting can never be applied mid-show.
     */
    public int reload() {
        this.plugin.reloadConfig();
        PluginSettings newSettings = PluginSettings.load(this.plugin.getConfig(), this.plugin.getLogger());
        StyleRegistry newStyles = StyleLoader.load(this.plugin.getConfig(), newSettings, this.plugin.getLogger());
        this.simulation.cancelAll();
        this.countdowns.clear();
        this.settings = newSettings;
        this.styles = newStyles;
        this.rebuild();
        return newStyles.size();
    }

    public void cancelAll() {
        this.simulation.cancelAll();
        this.countdowns.clear();
    }

    public void shutdown() {
        if (this.taskId != -1) {
            Bukkit.getScheduler().cancelTask(this.taskId);
            this.taskId = -1;
        }
        if (this.simulation != null) {
            this.simulation.cancelAll();
        }
        this.countdowns.clear();
    }

    public PluginSettings getSettings() {
        return this.settings;
    }

    public StyleRegistry getStyles() {
        return this.styles;
    }

    private static final class Countdown {

        private final long launchTick;
        private final String displayName;
        private int lastSeconds = -1;

        private Countdown(long launchTick, String displayName) {
            this.launchTick = launchTick;
            this.displayName = displayName;
        }
    }
}
