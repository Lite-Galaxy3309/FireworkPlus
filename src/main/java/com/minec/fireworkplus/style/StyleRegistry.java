package com.minec.fireworkplus.style;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Resolves style ids, aliases and {@code a+b} composite styles.
 */
public final class StyleRegistry {

    /** Names owned by the command dispatcher and therefore unavailable to styles. */
    public static final Set<String> RESERVED = Collections.unmodifiableSet(new HashSet<String>(
            Arrays.asList("reload", "list", "info", "stop", "help", "random")));

    private final Map<String, FireworkStyle> styles = new HashMap<String, FireworkStyle>();
    private final Map<String, String> aliases = new HashMap<String, String>();
    private final int maxLayers;

    public StyleRegistry(int maxLayers) {
        this.maxLayers = maxLayers;
    }

    public void register(FireworkStyle style) {
        String id = style.getId().toLowerCase(Locale.ROOT);
        this.styles.put(id, style);
        for (String alias : style.getAliases()) {
            if (alias != null && !alias.trim().isEmpty()) {
                this.aliases.put(alias.trim().toLowerCase(Locale.ROOT), id);
            }
        }
    }

    public FireworkStyle find(String token) {
        if (token == null) {
            return null;
        }
        String key = token.trim().toLowerCase(Locale.ROOT);
        FireworkStyle style = this.styles.get(key);
        if (style != null) {
            return style;
        }
        String canonical = this.aliases.get(key);
        return canonical == null ? null : this.styles.get(canonical);
    }

    /**
     * Resolves a single style or a {@code +} separated sequence of styles.
     * {@code random} picks a random registered style.
     */
    public FireworkStyle resolve(String spec, Random random) throws StyleException {
        if (spec == null || spec.trim().isEmpty()) {
            throw new StyleException("烟花类型不能为空");
        }
        String[] tokens = spec.split("\\+", -1);
        List<FireworkStyle> components = new ArrayList<FireworkStyle>();
        List<String> canonicalIds = new ArrayList<String>();
        List<String> displayNames = new ArrayList<String>();
        for (String raw : tokens) {
            String token = raw.trim();
            if (token.isEmpty()) {
                throw new StyleException("组合类型中存在空项，例如 star++burst");
            }
            FireworkStyle component;
            if ("random".equalsIgnoreCase(token)) {
                component = pickRandom(random);
            } else {
                component = find(token);
            }
            if (component == null) {
                throw new StyleException("未知烟花类型: " + token + "；使用 /firework list 查看全部样式");
            }
            components.add(component);
            canonicalIds.add(component.getId());
            displayNames.add(component.getDisplayName());
        }
        if (components.size() == 1) {
            return components.get(0);
        }
        List<BurstLayer> layers = new ArrayList<BurstLayer>();
        for (FireworkStyle component : components) {
            layers.addAll(component.getLayers());
        }
        if (layers.size() > this.maxLayers) {
            throw new StyleException("组合后的爆炸层数 " + layers.size()
                    + " 超过上限 " + this.maxLayers + "，请减少组合数量或调高 max-layers");
        }
        return new FireworkStyle(
                join(canonicalIds, "+"),
                join(displayNames, " &7+ "),
                "组合烟花: " + join(canonicalIds, " + "),
                layers,
                Collections.<String>emptyList(),
                false);
    }

    private FireworkStyle pickRandom(Random random) throws StyleException {
        List<FireworkStyle> candidates = new ArrayList<FireworkStyle>(this.styles.values());
        if (candidates.isEmpty()) {
            throw new StyleException("没有可用的烟花样式");
        }
        return candidates.get(random.nextInt(candidates.size()));
    }

    public List<FireworkStyle> getStyles() {
        List<FireworkStyle> result = new ArrayList<FireworkStyle>(this.styles.values());
        Collections.sort(result, new Comparator<FireworkStyle>() {
            @Override
            public int compare(FireworkStyle a, FireworkStyle b) {
                return a.getId().compareToIgnoreCase(b.getId());
            }
        });
        return result;
    }

    public List<String> getCanonicalIds() {
        List<String> result = new ArrayList<String>();
        for (FireworkStyle style : getStyles()) {
            result.add(style.getId());
        }
        return result;
    }

    public int size() {
        return this.styles.size();
    }

    public int getMaxLayers() {
        return this.maxLayers;
    }

    private static String join(List<String> values, String separator) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < values.size(); ++i) {
            if (i > 0) {
                builder.append(separator);
            }
            builder.append(values.get(i));
        }
        return builder.toString();
    }
}
