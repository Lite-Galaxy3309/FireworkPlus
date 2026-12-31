package com.minec.fireworkplus.style;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * An immutable named firework style. A style contains one or more burst layers;
 * multiple layers burst two ticks apart, matching vanilla multi-explosion NBT
 * fireworks.
 */
public final class FireworkStyle {

    private final String id;
    private final String displayName;
    private final String description;
    private final List<BurstLayer> layers;
    private final List<String> aliases;
    private final boolean builtIn;

    public FireworkStyle(String id, String displayName, String description,
                         List<BurstLayer> layers, List<String> aliases, boolean builtIn) {
        if (id == null || id.trim().isEmpty()) {
            throw new IllegalArgumentException("样式 id 不能为空");
        }
        if (layers == null || layers.isEmpty()) {
            throw new IllegalArgumentException("样式至少需要一个爆炸层");
        }
        this.id = id.trim();
        this.displayName = displayName == null || displayName.trim().isEmpty() ? this.id : displayName;
        this.description = description == null ? "" : description;
        this.layers = Collections.unmodifiableList(new ArrayList<BurstLayer>(layers));
        this.aliases = Collections.unmodifiableList(new ArrayList<String>(aliases == null
                ? Collections.<String>emptyList() : aliases));
        this.builtIn = builtIn;
    }

    public String getId() {
        return this.id;
    }

    public String getDisplayName() {
        return this.displayName;
    }

    public String getDescription() {
        return this.description;
    }

    public List<BurstLayer> getLayers() {
        return this.layers;
    }

    public List<String> getAliases() {
        return this.aliases;
    }

    public boolean isBuiltIn() {
        return this.builtIn;
    }

    public boolean hasFlicker() {
        for (BurstLayer layer : this.layers) {
            if (layer.isFlicker()) {
                return true;
            }
        }
        return false;
    }

    public boolean hasLargeBall() {
        for (BurstLayer layer : this.layers) {
            if (layer.getShape() == ShapeType.LARGE_BALL) {
                return true;
            }
        }
        return false;
    }

    /**
     * Applies command-line overrides to every layer.
     */
    public FireworkStyle withOverrides(List<Integer> colors, List<Integer> fadeColors,
                                       Boolean trail, Boolean flicker, Double scale) {
        List<BurstLayer> changed = new ArrayList<BurstLayer>(this.layers.size());
        for (BurstLayer layer : this.layers) {
            changed.add(layer.withOverrides(colors, fadeColors, trail, flicker, scale));
        }
        return new FireworkStyle(this.id, this.displayName, this.description, changed, this.aliases, this.builtIn);
    }
}
