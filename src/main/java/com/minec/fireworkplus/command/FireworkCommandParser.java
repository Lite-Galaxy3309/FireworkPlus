package com.minec.fireworkplus.command;

import com.minec.fireworkplus.config.PluginSettings;
import com.minec.fireworkplus.util.ColorUtil;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Parses the argument list of {@code /firework}.
 *
 * <pre>
 * /firework &lt;type&gt; [x y z] [countdown] [count] [options]
 * </pre>
 *
 * Positional numbers are coordinates when there are at least three of them
 * (or when the first one is a relative coordinate such as {@code ~}). One or
 * two positional numbers after the type are countdown and count. Named options
 * remove all ambiguity: {@code --pos x y z --delay 3 --count 5}.
 */
public final class FireworkCommandParser {

    private static final double MAX_WORLD_COORDINATE = 30000000.0D;

    private FireworkCommandParser() {
    }

    public static LaunchRequest parse(String[] args, SourcePosition source, PluginSettings settings)
            throws ParseException {
        if (args == null || args.length == 0) {
            throw new ParseException("缺少烟花类型；使用 /firework help 查看用法");
        }
        String typeSpec = args[0].trim();
        if (typeSpec.isEmpty()) {
            throw new ParseException("烟花类型不能为空");
        }

        boolean posOptionUsed = false;
        String[] posTokens = null;
        List<String> positional = new ArrayList<String>();
        String worldOption = null;
        Double delayOption = null;
        Integer countOption = null;
        Double intervalOption = null;
        List<Integer> colorsOverride = null;
        List<Integer> fadeOverride = null;
        Boolean trailOverride = null;
        Boolean flickerOverride = null;
        Double scaleOverride = null;
        boolean silent = false;

        for (int i = 1; i < args.length; ++i) {
            String token = args[i];
            ParsedOption option = parseOption(token);
            if (option == null) {
                positional.add(token);
                continue;
            }
            String name = option.name;
            if ("pos".equals(name)) {
                if (posOptionUsed) {
                    throw new ParseException("坐标被重复指定");
                }
                if (option.inlineValue != null) {
                    throw new ParseException("--pos 需要紧跟三个坐标，例如 --pos 100 80 100");
                }
                if (i + 3 >= args.length) {
                    throw new ParseException("--pos 需要三个坐标");
                }
                posTokens = new String[]{args[i + 1], args[i + 2], args[i + 3]};
                posOptionUsed = true;
                i += 3;
            } else if ("delay".equals(name)) {
                if (delayOption != null) {
                    throw new ParseException("倒计时被重复指定");
                }
                String value = valueOf(option, args, i, "--delay");
                if (option.inlineValue == null) {
                    i++;
                }
                double seconds = parseSeconds(value, "倒计时", settings.getMaxCountdownSeconds());
                delayOption = Double.valueOf(seconds);
            } else if ("count".equals(name)) {
                if (countOption != null) {
                    throw new ParseException("次数被重复指定");
                }
                String value = valueOf(option, args, i, "--count");
                if (option.inlineValue == null) {
                    i++;
                }
                countOption = Integer.valueOf(parseCount(value, settings));
            } else if ("interval".equals(name)) {
                if (intervalOption != null) {
                    throw new ParseException("间隔被重复指定");
                }
                String value = valueOf(option, args, i, "--interval");
                if (option.inlineValue == null) {
                    i++;
                }
                intervalOption = Double.valueOf(parseSeconds(value, "间隔", settings.getMaxIntervalSeconds()));
            } else if ("world".equals(name)) {
                if (worldOption != null) {
                    throw new ParseException("世界被重复指定");
                }
                String value = valueOf(option, args, i, "--world");
                if (option.inlineValue == null) {
                    i++;
                }
                if (value.trim().isEmpty()) {
                    throw new ParseException("世界名称不能为空");
                }
                worldOption = value.trim();
            } else if ("colors".equals(name)) {
                String value = valueOf(option, args, i, "--colors");
                if (option.inlineValue == null) {
                    i++;
                }
                List<Integer> parsed = parsePalette(value, false);
                if (parsed.isEmpty()) {
                    throw new ParseException("--colors 至少需要一种颜色");
                }
                colorsOverride = parsed;
            } else if ("fade".equals(name)) {
                String value = valueOf(option, args, i, "--fade");
                if (option.inlineValue == null) {
                    i++;
                }
                fadeOverride = isNone(value) ? Collections.<Integer>emptyList() : parsePalette(value, true);
            } else if ("scale".equals(name)) {
                String value = valueOf(option, args, i, "--scale");
                if (option.inlineValue == null) {
                    i++;
                }
                double parsed = parseFinite(value, "--scale");
                if (parsed < 0.05D || parsed > 4.0D) {
                    throw new ParseException("--scale 必须在 0.05 到 4.0 之间");
                }
                scaleOverride = Double.valueOf(parsed);
            } else if ("trail".equals(name)) {
                requireNoInlineValue(option);
                trailOverride = Boolean.TRUE;
            } else if ("no-trail".equals(name)) {
                requireNoInlineValue(option);
                trailOverride = Boolean.FALSE;
            } else if ("flicker".equals(name)) {
                requireNoInlineValue(option);
                flickerOverride = Boolean.TRUE;
            } else if ("no-flicker".equals(name)) {
                requireNoInlineValue(option);
                flickerOverride = Boolean.FALSE;
            } else if ("silent".equals(name)) {
                requireNoInlineValue(option);
                silent = true;
            } else {
                throw new ParseException("未知选项: " + token + "；使用 /firework help 查看用法");
            }
        }

        boolean hasPositionalDelay = false;
        Double positionalDelay = null;
        boolean hasPositionalCount = false;
        Integer positionalCount = null;
        boolean coordsProvided;
        String[] coordinateTokens;

        if (posOptionUsed) {
            if (positional.size() > 2) {
                throw new ParseException("--pos 模式下只能再跟 [倒计时] [次数] 两个位置参数");
            }
            if (positional.size() >= 1) {
                positionalDelay = Double.valueOf(parseSeconds(positional.get(0), "倒计时",
                        settings.getMaxCountdownSeconds()));
                hasPositionalDelay = true;
            }
            if (positional.size() == 2) {
                positionalCount = Integer.valueOf(parseCount(positional.get(1), settings));
                hasPositionalCount = true;
            }
            coordsProvided = true;
            coordinateTokens = posTokens;
        } else if (positional.size() >= 3 || (!positional.isEmpty() && positional.get(0).startsWith("~"))) {
            if (positional.size() < 3) {
                throw new ParseException("坐标必须同时给出 x y z 三个值");
            }
            if (positional.size() > 5) {
                throw new ParseException("坐标之后的参数最多为 [倒计时] [次数] 两个");
            }
            coordinateTokens = new String[]{positional.get(0), positional.get(1), positional.get(2)};
            coordsProvided = true;
            if (positional.size() >= 4) {
                positionalDelay = Double.valueOf(parseSeconds(positional.get(3), "倒计时",
                        settings.getMaxCountdownSeconds()));
                hasPositionalDelay = true;
            }
            if (positional.size() == 5) {
                positionalCount = Integer.valueOf(parseCount(positional.get(4), settings));
                hasPositionalCount = true;
            }
        } else {
            if (positional.size() > 2) {
                throw new ParseException("无法解析位置参数");
            }
            if (positional.size() >= 1) {
                positionalDelay = Double.valueOf(parseSeconds(positional.get(0), "倒计时",
                        settings.getMaxCountdownSeconds()));
                hasPositionalDelay = true;
            }
            if (positional.size() == 2) {
                positionalCount = Integer.valueOf(parseCount(positional.get(1), settings));
                hasPositionalCount = true;
            }
            coordsProvided = false;
            coordinateTokens = null;
        }

        if (delayOption != null && hasPositionalDelay) {
            throw new ParseException("倒计时被重复指定：请只使用位置参数或 --delay 其中一种");
        }
        if (countOption != null && hasPositionalCount) {
            throw new ParseException("次数被重复指定：请只使用位置参数或 --count 其中一种");
        }

        double x;
        double y;
        double z;
        String worldName;
        double countdown;
        if (coordsProvided) {
            x = parseCoordinate(coordinateTokens[0], source, "X");
            y = parseCoordinate(coordinateTokens[1], source, "Y");
            z = parseCoordinate(coordinateTokens[2], source, "Z");
            worldName = worldOption != null ? worldOption : (source == null ? null : source.getWorldName());
            if (worldName == null || worldName.trim().isEmpty()) {
                throw new ParseException("控制台执行时必须用 --world 指定世界");
            }
            if (delayOption != null) {
                countdown = delayOption.doubleValue();
            } else if (hasPositionalDelay) {
                countdown = positionalDelay.doubleValue();
            } else {
                countdown = settings.getDefaultCountdownWithPosition();
            }
        } else {
            if (source == null) {
                throw new ParseException("控制台执行时必须用 x y z 或 --pos 指定坐标");
            }
            worldName = worldOption != null ? worldOption : source.getWorldName();
            if (worldName == null || worldName.trim().isEmpty()) {
                throw new ParseException("无法确定世界名称");
            }
            x = source.getX();
            y = source.getY() + settings.getDefaultTargetHeight();
            z = source.getZ();
            if (delayOption != null) {
                countdown = delayOption.doubleValue();
            } else if (hasPositionalDelay) {
                countdown = positionalDelay.doubleValue();
            } else {
                countdown = settings.getDefaultCountdown();
            }
        }

        validateCoordinates(x, y, z);
        double interval = intervalOption == null
                ? settings.getDefaultInterval() : intervalOption.doubleValue();
        int count = countOption != null
                ? countOption.intValue() : (hasPositionalCount ? positionalCount.intValue() : settings.getDefaultCount());
        double ascentSeconds = settings.isRocketEnabled() && settings.getRocketFlightTicks() > 0
                ? (double) settings.getRocketFlightTicks() / 20.0D : 0.0D;
        double totalSeconds = countdown + (double) (count - 1) * interval + ascentSeconds;
        if (totalSeconds > settings.getMaxTotalSeconds()) {
            throw new ParseException("整场演出需要 " + trim(totalSeconds) + " 秒，超过上限 "
                    + trim(settings.getMaxTotalSeconds()) + " 秒");
        }

        return new LaunchRequest(typeSpec, worldName, x, y, z, countdown, count, interval,
                colorsOverride, fadeOverride, trailOverride, flickerOverride, scaleOverride, silent);
    }

    private static String valueOf(ParsedOption option, String[] args, int index, String label)
            throws ParseException {
        if (option.inlineValue != null) {
            return option.inlineValue;
        }
        if (index + 1 >= args.length) {
            throw new ParseException(label + " 缺少参数");
        }
        return args[index + 1];
    }

    private static void requireNoInlineValue(ParsedOption option) throws ParseException {
        if (option.inlineValue != null) {
            throw new ParseException("--" + option.name + " 不接受参数");
        }
    }

    private static ParsedOption parseOption(String token) throws ParseException {
        if (token == null || !token.startsWith("-") || "-".equals(token)) {
            return null;
        }
        if (token.startsWith("--")) {
            String body = token.substring(2);
            if (body.isEmpty()) {
                return null;
            }
            String name = body;
            String inline = null;
            int eq = body.indexOf('=');
            if (eq >= 0) {
                name = body.substring(0, eq);
                inline = body.substring(eq + 1);
            }
            name = name.toLowerCase(Locale.ROOT).replace('_', '-');
            if ("color".equals(name)) {
                name = "colors";
            } else if ("no-trail".equals(name)) {
                name = "no-trail";
            }
            if (!isKnownLongOption(name)) {
                throw new ParseException("未知选项: " + token + "；使用 /firework help 查看用法");
            }
            return new ParsedOption(name, inline);
        }
        // A single dash followed by a letter is a short option. Negative numbers
        // (-10, -.5) remain positional numbers.
        if (token.length() == 2 && Character.isLetter(token.charAt(1))) {
            char shortName = Character.toLowerCase(token.charAt(1));
            String name;
            if (shortName == 'p') {
                name = "pos";
            } else if (shortName == 'd') {
                name = "delay";
            } else if (shortName == 'c') {
                name = "count";
            } else if (shortName == 'i') {
                name = "interval";
            } else if (shortName == 'w') {
                name = "world";
            } else if (shortName == 'h') {
                throw new ParseException("帮助请使用 /firework help");
            } else {
                throw new ParseException("未知选项: " + token + "；使用 /firework help 查看用法");
            }
            return new ParsedOption(name, null);
        }
        return null;
    }

    private static boolean isKnownLongOption(String name) {
        return "pos".equals(name) || "delay".equals(name) || "count".equals(name)
                || "interval".equals(name) || "world".equals(name) || "colors".equals(name)
                || "fade".equals(name) || "scale".equals(name) || "trail".equals(name)
                || "no-trail".equals(name) || "flicker".equals(name) || "no-flicker".equals(name)
                || "silent".equals(name);
    }

    private static double parseCoordinate(String token, SourcePosition source, String axis) throws ParseException {
        if (token == null || token.trim().isEmpty()) {
            throw new ParseException(axis + " 坐标不能为空");
        }
        String value = token.trim();
        if (value.startsWith("^")) {
            throw new ParseException("不支持局部坐标 ^，请使用 ~ 相对坐标或绝对坐标");
        }
        if (value.startsWith("~")) {
            if (source == null) {
                throw new ParseException("相对坐标 ~ 只能由玩家执行");
            }
            double base;
            if ("X".equals(axis)) {
                base = source.getX();
            } else if ("Y".equals(axis)) {
                base = source.getY();
            } else {
                base = source.getZ();
            }
            String remainder = value.substring(1);
            if (remainder.isEmpty()) {
                return base;
            }
            return base + parseFinite(remainder, axis + " 坐标");
        }
        return parseFinite(value, axis + " 坐标");
    }

    private static void validateCoordinates(double x, double y, double z) throws ParseException {
        if (Math.abs(x) > MAX_WORLD_COORDINATE || Math.abs(z) > MAX_WORLD_COORDINATE) {
            throw new ParseException("X/Z 坐标超出世界范围（±30000000）");
        }
        if (y < -2048.0D || y > 4096.0D) {
            throw new ParseException("Y 坐标超出允许范围（-2048 到 4096）");
        }
    }

    private static double parseSeconds(String value, String label, double max) throws ParseException {
        double seconds = parseFinite(value, label);
        if (seconds < 0.0D || seconds > max) {
            throw new ParseException(label + "必须在 0 到 " + trim(max) + " 秒之间");
        }
        return seconds;
    }

    private static double parseFinite(String value, String label) throws ParseException {
        if (value == null) {
            throw new ParseException(label + " 不能为空");
        }
        try {
            double parsed = Double.parseDouble(value.trim());
            if (Double.isNaN(parsed) || Double.isInfinite(parsed)) {
                throw new ParseException(label + " 不是有效数字: " + value);
            }
            return parsed;
        } catch (NumberFormatException ex) {
            throw new ParseException(label + " 不是有效数字: " + value);
        }
    }

    private static int parseCount(String value, PluginSettings settings) throws ParseException {
        if (value == null) {
            throw new ParseException("次数不能为空");
        }
        int count;
        try {
            count = Integer.parseInt(value.trim());
        } catch (NumberFormatException ex) {
            throw new ParseException("次数必须是整数: " + value);
        }
        if (count < 1 || count > settings.getMaxCount()) {
            throw new ParseException("次数必须在 1 到 " + settings.getMaxCount() + " 之间");
        }
        return count;
    }

    private static List<Integer> parsePalette(String value, boolean allowEmpty) throws ParseException {
        if (value == null || value.trim().isEmpty()) {
            if (allowEmpty) {
                return new ArrayList<Integer>();
            }
            throw new ParseException("颜色列表不能为空");
        }
        List<String> tokens = Arrays.asList(value.split(","));
        try {
            return ColorUtil.parsePalette(tokens);
        } catch (IllegalArgumentException ex) {
            throw new ParseException(ex.getMessage());
        }
    }

    private static boolean isNone(String value) {
        if (value == null) {
            return false;
        }
        String trimmed = value.trim();
        return "none".equalsIgnoreCase(trimmed) || "off".equalsIgnoreCase(trimmed)
                || "clear".equalsIgnoreCase(trimmed) || "-".equals(trimmed);
    }

    private static String trim(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.000001D) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.valueOf(value);
    }

    private static final class ParsedOption {
        private final String name;
        private final String inlineValue;

        private ParsedOption(String name, String inlineValue) {
            this.name = name;
            this.inlineValue = inlineValue;
        }
    }
}
