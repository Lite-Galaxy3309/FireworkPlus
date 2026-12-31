package com.minec.fireworkplus.bukkit;

import org.bukkit.World;

import java.util.HashMap;
import java.util.Map;

/**
 * Assigns small integer ids to worlds so the pure simulation never has to
 * carry Bukkit objects.
 */
final class WorldIds {

    private final Map<String, Integer> idsByName = new HashMap<String, Integer>();
    private final Map<Integer, World> worldsById = new HashMap<Integer, World>();
    private int nextId = 1;

    int idFor(World world) {
        String name = world.getName();
        Integer existing = this.idsByName.get(name);
        int id;
        if (existing == null) {
            id = this.nextId++;
            this.idsByName.put(name, Integer.valueOf(id));
        } else {
            id = existing.intValue();
        }
        this.worldsById.put(Integer.valueOf(id), world);
        return id;
    }

    World get(int id) {
        return this.worldsById.get(Integer.valueOf(id));
    }
}
