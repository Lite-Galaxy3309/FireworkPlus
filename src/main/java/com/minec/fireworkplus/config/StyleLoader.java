package com.minec.fireworkplus.config;

import com.minec.fireworkplus.style.BuiltInStyles;
import com.minec.fireworkplus.style.BurstLayer;
import com.minec.fireworkplus.style.FireworkStyle;
import com.minec.fireworkplus.style.ShapeType;
import com.minec.fireworkplus.style.StyleRegistry;
import com.minec.fireworkplus.util.ColorUtil;
import com.minec.fireworkplus.util.Vec3;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Builds a {@link StyleRegistry} from the built-in styles plus the
 * {@code styles:} section of config.yml.
 */
public final class StyleLoader {

    private static final Pattern SAFE_ID = Pattern.compile("[a-z0-9][a-z0-9_\\-]*");

    private StyleLoader() {
    }

    public static StyleRegistry load(FileConfiguration config, PluginSettings settings, Logger logger) {
        StyleRegistry registry = new StyleRegistry(settings.getMaxLayers());
        for (FireworkStyle style : BuiltInStyles.create()) {
            registry.register(style);
        }

        ConfigurationSection root = config.getConfigurationSection("styles");
        if (root == null) {
            return registry;
        }
        for (String key : root.getKeys(false)) {
            try {
                FireworkStyle style = parseStyle(config, root, key, settings);
                registry.register(style);
                if (logger != null) {
                    logger.info("已加载自定义样式 " + style.getId() + "（" + style.getLayers().size() + " 层）");
                }
            } catch (Exception ex) {
                if (logger != null) {
                    logger.warning("跳过无效样式 '" + key + "': " + ex.getMessage());
                }
            }
        }
        return registry;
    }

    private static FireworkStyle parseStyle(FileConfiguration config, ConfigurationSection root, String key,
                                            PluginSettings settings) {
        String id = key.trim().toLowerCase(Locale.ROOT);
        if (!SAFE_ID.matcher(id).matches()) {
            throw new IllegalArgumentException("样式 id 只能包含小写字母、数字、下划线和连字符");
        }
        if (StyleRegistry.RESERVED.contains(id)) {
            throw new IllegalArgumentException("样式 id 不能使用命令保留字 " + id);
        }
        ConfigurationSection section = root.getConfigurationSection(key);
        if (section == null) {
            throw new IllegalArgumentException("不是一个样式配置节");
        }
        List<Map<?, ?>> rawLayers = section.getMapList("layers");
        if (rawLayers.isEmpty()) {
            throw new IllegalArgumentException("至少需要 layers 列表中的一项");
        }
        if (rawLayers.size() > settings.getMaxLayers()) {
            throw new IllegalArgumentException("爆炸层数超过上限 " + settings.getMaxLayers());
        }

        String displayName = section.getString("display-name", id);
        String description = section.getString("description", "");
        List<String> aliases = splitStrings(section.get("aliases"));
        for (String alias : aliases) {
            String lowered = alias.toLowerCase(Locale.ROOT);
            if (alias.length() > 32) {
                throw new IllegalArgumentException("别名过长: " + alias);
            }
            if (lowered.contains("+")) {
                throw new IllegalArgumentException("别名不能包含 '+': " + alias);
            }
            if (StyleRegistry.RESERVED.contains(lowered)) {
                throw new IllegalArgumentException("别名不能使用命令保留字: " + alias);
            }
        }

        List<BurstLayer> layers = new ArrayList<BurstLayer>(rawLayers.size());
        for (int i = 0; i < rawLayers.size(); ++i) {
            layers.add(parseLayer(rawLayers.get(i), i + 1, settings));
        }
        return new FireworkStyle(id, displayName, description, layers, aliases, false);
    }

    private static BurstLayer parseLayer(Map<?, ?> map, int index, PluginSettings settings) {
        if (map == null) {
            throw new IllegalArgumentException("第 " + index + " 层为空");
        }
        Object shapeValue = map.get("shape");
        if (shapeValue == null) {
            throw new IllegalArgumentException("第 " + index + " 层缺少 shape");
        }
        ShapeType shape = ShapeType.fromName(String.valueOf(shapeValue));
        if (shape == null) {
            throw new IllegalArgumentException("第 " + index + " 层未知 shape: " + shapeValue);
        }

        BurstLayer.Builder builder = BurstLayer.builder(shape);

        Object colorsValue = map.get("colors");
        List<String> colorTokens = splitStrings(colorsValue);
        List<Integer> colors = colorTokens.isEmpty()
                ? new ArrayList<Integer>(settings.getDefaultColors())
                : ColorUtil.parsePalette(colorTokens);
        if (colors.isEmpty()) {
            colors = new ArrayList<Integer>(settings.getDefaultColors());
        }
        builder.colors(colors);

        if (map.containsKey("fade")) {
            List<String> fadeTokens = splitStrings(map.get("fade"));
            if (fadeTokens.size() == 1 && isNoneToken(fadeTokens.get(0))) {
                fadeTokens = Collections.emptyList();
            }
            builder.fadeColors(ColorUtil.parsePalette(fadeTokens));
        } else {
            builder.fadeColors(settings.getDefaultFadeColors());
        }

        builder.trail(booleanValue(map, "trail", false));
        builder.flicker(booleanValue(map, "flicker", false));
        builder.scale(doubleValue(map, "scale", 1.0D));
        builder.speed(doubleValue(map, "speed", shape.getDefaultSpeed()));
        builder.count(intValue(map, "count", shape.getDefaultCount()));
        builder.jitter(doubleValue(map, "jitter", shape.getDefaultJitter()));
        builder.delayTicks(intValue(map, "delay", 0));
        builder.gravity(doubleValue(map, "gravity", 0.1D));
        builder.lifetimeBase(intValue(map, "lifetime", 48));
        builder.yawDegrees(doubleValue(map, "yaw", 0.0D));
        builder.tiltDegrees(doubleValue(map, "tilt", 0.0D));
        builder.plane(stringValue(map, "plane", "xy"));

        if (shape == ShapeType.CUSTOM) {
            builder.vectors(parseVectors(map.get("vectors"), index));
        }
        return builder.build();
    }

    private static List<Vec3> parseVectors(Object value, int layerIndex) {
        if (!(value instanceof List)) {
            throw new IllegalArgumentException("第 " + layerIndex + " 层的 vectors 必须是 [[x,y,z], ...] 形式");
        }
        List<?> raw = (List<?>) value;
        List<Vec3> result = new ArrayList<Vec3>(raw.size());
        for (Object item : raw) {
            if (!(item instanceof List)) {
                throw new IllegalArgumentException("第 " + layerIndex + " 层 vectors 的每一项必须是三个数字");
            }
            List<?> coords = (List<?>) item;
            if (coords.size() != 3) {
                throw new IllegalArgumentException("第 " + layerIndex + " 层 vectors 的每一项必须是三个数字");
            }
            double x = toDouble(coords.get(0), "vectors.x");
            double y = toDouble(coords.get(1), "vectors.y");
            double z = toDouble(coords.get(2), "vectors.z");
            result.add(new Vec3(x, y, z));
        }
        return result;
    }

    private static boolean isNoneToken(String token) {
        String value = token.trim();
        return "none".equalsIgnoreCase(value) || "off".equalsIgnoreCase(value)
                || "clear".equalsIgnoreCase(value) || "-".equals(value);
    }

    private static List<String> splitStrings(Object value) {
        List<String> tokens = new ArrayList<String>();
        if (value == null) {
            return tokens;
        }
        if (value instanceof List) {
            for (Object item : (List<?>) value) {
                if (item != null) {
                    tokens.add(String.valueOf(item));
                }
            }
            return tokens;
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty()) {
            return tokens;
        }
        for (String part : text.split(",")) {
            if (!part.trim().isEmpty()) {
                tokens.add(part.trim());
            }
        }
        return tokens;
    }

    private static double doubleValue(Map<?, ?> map, String key, double fallback) {
        Object value = map.get(key);
        if (value == null) {
            return fallback;
        }
        return toDouble(value, key);
    }

    private static double toDouble(Object value, String key) {
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(value).trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(key + " 不是有效数字: " + value);
        }
    }

    private static int intValue(Map<?, ?> map, String key, int fallback) {
        Object value = map.get(key);
        if (value == null) {
            return fallback;
        }
        double number = toDouble(value, key);
        if (number < Integer.MIN_VALUE || number > Integer.MAX_VALUE) {
            throw new IllegalArgumentException(key + " 超出整数范围");
        }
        return (int) Math.round(number);
    }

    private static boolean booleanValue(Map<?, ?> map, String key, boolean fallback) {
        Object value = map.get(key);
        if (value == null) {
            return fallback;
        }
        if (value instanceof Boolean) {
            return ((Boolean) value).booleanValue();
        }
        return Boolean.parseBoolean(String.valueOf(value).trim());
    }

    private static String stringValue(Map<?, ?> map, String key, String fallback) {
        Object value = map.get(key);
        return value == null ? fallback : String.valueOf(value).trim();
    }
}
