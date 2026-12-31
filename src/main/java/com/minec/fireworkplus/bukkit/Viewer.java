package com.minec.fireworkplus.bukkit;

import org.bukkit.entity.Player;

/**
 * A player and their position, captured once per server tick for cheap
 * distance filtering while many particles are sent.
 */
final class Viewer {

    final Player player;
    final double x;
    final double y;
    final double z;

    Viewer(Player player, double x, double y, double z) {
        this.player = player;
        this.x = x;
        this.y = y;
        this.z = z;
    }
}
