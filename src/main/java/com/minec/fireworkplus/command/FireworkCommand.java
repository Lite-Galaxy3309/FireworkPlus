package com.minec.fireworkplus.command;

import com.minec.fireworkplus.FireworkPlusPlugin;
import com.minec.fireworkplus.bukkit.FireworkService;
import com.minec.fireworkplus.config.PluginSettings;
import com.minec.fireworkplus.sim.CapacityException;
import com.minec.fireworkplus.style.BurstLayer;
import com.minec.fireworkplus.style.FireworkStyle;
import com.minec.fireworkplus.style.StyleException;
import com.minec.fireworkplus.style.StyleRegistry;
import com.minec.fireworkplus.util.ColorUtil;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.BlockCommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * /firework command implementation, including help, style listing, reload and
 * stop subcommands, and contextual tab completion.
 */
public final class FireworkCommand implements CommandExecutor, TabCompleter {

    private static final String PREFIX = "&8[&6烟花&8] &7";
    private static final String[] SUBCOMMANDS = new String[]{"help", "list", "info", "reload", "stop"};
    private static final String[] OPTIONS = new String[]{
            "--pos", "--delay", "--count", "--interval", "--world", "--colors", "--fade", "--scale",
            "--trail", "--no-trail", "--flicker", "--no-flicker", "--silent", "-p", "-d", "-c", "-i", "-w"
    };
    private static final String[] PALETTE_NAMES = new String[]{
            "red", "gold", "aqua", "green", "blue", "light_purple", "white", "yellow", "orange",
            "pink", "purple", "rainbow"
    };

    private final FireworkPlusPlugin plugin;

    public FireworkCommand(FireworkPlusPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length == 0) {
            this.sendHelp(sender);
            return true;
        }
        if (this.hasHelpFlag(args)) {
            this.sendHelp(sender);
            return true;
        }
        String first = args[0].toLowerCase(Locale.ROOT);
        if ("help".equals(first)) {
            this.sendHelp(sender);
            return true;
        }
        if ("list".equals(first)) {
            this.listStyles(sender);
            return true;
        }
        if ("info".equals(first)) {
            this.showInfo(sender, args);
            return true;
        }
        if ("reload".equals(first)) {
            this.reload(sender);
            return true;
        }
        if ("stop".equals(first)) {
            this.stop(sender);
            return true;
        }
        this.launch(sender, args);
        return true;
    }

    private boolean hasHelpFlag(String[] args) {
        for (String arg : args) {
            if ("-h".equals(arg) || "--help".equals(arg)) {
                return true;
            }
        }
        return false;
    }

    private void launch(CommandSender sender, String[] args) {
        // Console, RCON and command blocks are already privileged server-side
        // sources. Only players need the explicit plugin permission.
        if (sender instanceof Player
                && !sender.hasPermission("fireworkplus.use")
                && !sender.hasPermission("fireworkplus.admin")) {
            this.send(sender, "&c你没有权限使用烟花命令（fireworkplus.use）");
            return;
        }
        FireworkService service = this.plugin.getFireworkService();
        if (service == null) {
            this.send(sender, "&c插件尚未就绪，请稍后再试");
            return;
        }
        SourcePosition source = null;
        if (sender instanceof Player) {
            Location location = ((Player) sender).getLocation();
            source = new SourcePosition(location.getWorld().getName(), location.getX(),
                    location.getY(), location.getZ());
        } else if (sender instanceof BlockCommandSender) {
            // Command blocks know their own world and position. Passing that
            // in makes absolute, relative (~) and omitted coordinates all work
            // from a command block, and lets the parser infer the world.
            Location location = ((BlockCommandSender) sender).getBlock().getLocation();
            source = new SourcePosition(location.getWorld().getName(), location.getX(),
                    location.getY(), location.getZ());
        }
        try {
            LaunchRequest request = FireworkCommandParser.parse(args, source, service.getSettings());
            World world = Bukkit.getWorld(request.getWorldName());
            if (world == null) {
                this.send(sender, "&c找不到世界: " + request.getWorldName());
                return;
            }
            FireworkStyle style = service.resolveStyle(request.getTypeSpec());
            if (!service.canSchedule(request.getCount())) {
                this.send(sender, "&c当前进行中的烟花过多，请稍后再试");
                return;
            }
            service.schedule(world, style, request);
            StringBuilder message = new StringBuilder();
            message.append(PREFIX).append("&a已安排 ")
                    .append(ChatColor.translateAlternateColorCodes('&', style.getDisplayName()))
                    .append(" &7→ &f").append(world.getName()).append(" &7(")
                    .append(formatCoordinate(request.getX())).append(", ")
                    .append(formatCoordinate(request.getY())).append(", ")
                    .append(formatCoordinate(request.getZ())).append(")");
            message.append(" &8| &7等待 &f").append(trim(request.getCountdownSeconds())).append(" 秒后发射");
            message.append(" &8| &7共 &f").append(request.getCount()).append(" 发");
            if (request.getCount() > 1 && request.getIntervalSeconds() > 0.0D) {
                message.append(" &7（每 ").append(trim(request.getIntervalSeconds())).append(" 秒一发）");
            }
            this.send(sender, message.toString());
        } catch (ParseException ex) {
            this.send(sender, "&c" + ex.getMessage());
        } catch (StyleException ex) {
            this.send(sender, "&c" + ex.getMessage());
        } catch (CapacityException ex) {
            this.send(sender, "&c" + ex.getMessage());
        }
    }

    private void listStyles(CommandSender sender) {
        FireworkService service = this.plugin.getFireworkService();
        if (service == null) {
            return;
        }
        List<FireworkStyle> styles = service.getStyles().getStyles();
        this.send(sender, "&6&lFireworkPlus 样式列表 &7（" + styles.size() + " 种）");
        for (FireworkStyle style : styles) {
            String display = ChatColor.translateAlternateColorCodes('&', style.getDisplayName());
            String suffix = style.isBuiltIn() ? "" : " &8(自定义)";
            this.send(sender, " &8- &e" + style.getId() + " &7- " + display + suffix);
        }
        this.send(sender, "&8提示: 用 + 组合多个样式，例如 &fstar+burst&8；用 /firework info <类型> 查看详情");
    }

    private void showInfo(CommandSender sender, String[] args) {
        if (args.length != 2) {
            this.send(sender, "&c用法: /firework info <类型>");
            return;
        }
        FireworkService service = this.plugin.getFireworkService();
        if (service == null) {
            return;
        }
        FireworkStyle style;
        try {
            style = service.resolveStyle(args[1]);
        } catch (StyleException ex) {
            this.send(sender, "&c" + ex.getMessage());
            return;
        }
        this.send(sender, "&6&l" + style.getId() + " &7- "
                + ChatColor.translateAlternateColorCodes('&', style.getDisplayName()));
        if (!style.getDescription().isEmpty()) {
            this.send(sender, "&7" + style.getDescription());
        }
        if (!style.getAliases().isEmpty()) {
            this.send(sender, "&8别名: &7" + join(style.getAliases(), ", "));
        }
        List<BurstLayer> layers = style.getLayers();
        this.send(sender, "&7爆炸层数: &f" + layers.size() + " &8（间隔 2 tick，延迟可自定义）");
        for (int i = 0; i < layers.size(); ++i) {
            BurstLayer layer = layers.get(i);
            StringBuilder line = new StringBuilder();
            line.append(" &8#").append(i + 1).append(" &f").append(layer.getShape().getId()).append(" &8| ");
            line.append("&7主色 ").append(hexList(layer.effectiveColors()));
            line.append(" &8| &7淡出 ").append(layer.hasFade() ? hexList(layer.getFadeColors()) : "无");
            line.append(" &8| &7拖尾 ").append(layer.isTrail() ? "&a是" : "&7否");
            line.append(" &7闪烁 ").append(layer.isFlicker() ? "&a是" : "&7否");
            line.append(" &8| &7扩散 &f").append(trim(layer.getScale()));
            line.append(" &7速度 &f").append(trim(layer.getSpeed()));
            line.append(" &7粒子 &f").append(layer.getCount());
            if (layer.getDelayTicks() > 0) {
                line.append(" &7延迟 &f").append(layer.getDelayTicks()).append("t");
            }
            this.send(sender, line.toString());
        }
    }

    private void reload(CommandSender sender) {
        if (!this.requireAdmin(sender)) {
            return;
        }
        FireworkService service = this.plugin.getFireworkService();
        if (service == null) {
            return;
        }
        try {
            int styleCount = service.reload();
            this.send(sender, "&a配置已重载，共 " + styleCount + " 种样式；进行中的烟花已停止。");
        } catch (Exception ex) {
            this.send(sender, "&c重载失败: " + ex.getMessage() + "（请查看控制台）");
            this.plugin.getLogger().log(java.util.logging.Level.SEVERE, "重载配置失败", ex);
        }
    }

    private void stop(CommandSender sender) {
        if (!this.requireAdmin(sender)) {
            return;
        }
        FireworkService service = this.plugin.getFireworkService();
        if (service != null) {
            service.cancelAll();
        }
        this.send(sender, "&a已停止全部进行中的烟花。");
    }

    private boolean requireAdmin(CommandSender sender) {
        if (sender instanceof Player && !sender.hasPermission("fireworkplus.admin")) {
            this.send(sender, "&c你没有权限执行该操作（fireworkplus.admin）");
            return false;
        }
        return true;
    }

    private void sendHelp(CommandSender sender) {
        this.send(sender, "&6&lFireworkPlus &7- Java 1.20.1 烟花效果移植");
        this.send(sender, "&e/firework <类型> [x y z] [倒计时] [次数] [选项]");
        this.send(sender, "&7类型: star、creeper、burst、heart、ring、globe... 或 star+creeper；random 随机");
        this.send(sender, "&7坐标: 省略时在你上方 " + trim(this.settings().getDefaultTargetHeight())
                + " 格；也可写 x y z 或 ~ ~10 ~。坐标是爆炸中心。");
        this.send(sender, "&7倒计时: 发射前等待的秒数；随后单粒子升空，到达坐标后爆炸（0 为立刻升空）。");
        this.send(sender, "&7倒计时会以 ActionBar 广播给所有在线玩家；命令方块执行也会广播。");
        this.send(sender, "&7次数: 烟花发数；默认间隔 " + trim(this.settings().getDefaultInterval()) + " 秒。");
        this.send(sender, "&7选项: &f--colors 红,金,#00FFD1 &7--fade 白|none &7--trail/--no-trail");
        this.send(sender, "&7      --flicker/--no-flicker &7--scale 1.0 &7--interval 0.4 &7--world world");
        this.send(sender, "&7      --pos x y z &7--silent &7（--silent 只静音，粒子照常）");
        this.send(sender, "&8示例: &f/firework creeper ~ ~12 ~ 2 3 --trail");
        this.send(sender, "&8      &f/firework heart 100 80 100 0 1 --colors 红,#FF7AA2 --fade 白 --flicker");
        this.send(sender, "&8      &f/firework star+burst ~ ~18 ~ 3 2 --interval 0.5");
        this.send(sender, "&8其他: &f/firework list&7、&f/firework info <类型>&7、&f/firework reload&7、&f/firework stop");
    }

    private PluginSettings settings() {
        FireworkService service = this.plugin.getFireworkService();
        return service == null ? null : service.getSettings();
    }

    private void send(CommandSender sender, String message) {
        sender.sendMessage(ChatColor.translateAlternateColorCodes('&', message));
    }

    private static String hexList(List<Integer> colors) {
        StringBuilder builder = new StringBuilder();
        int limit = Math.min(colors.size(), 6);
        for (int i = 0; i < limit; ++i) {
            if (i > 0) {
                builder.append(' ');
            }
            builder.append(ColorUtil.toHex(colors.get(i).intValue()));
        }
        if (colors.size() > limit) {
            builder.append("…");
        }
        return builder.toString();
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

    private static String formatCoordinate(double value) {
        return trim(value);
    }

    private static String trim(double value) {
        if (Math.abs(value - Math.rint(value)) < 0.000001D) {
            return String.valueOf((long) Math.rint(value));
        }
        return String.format(Locale.ROOT, "%.2f", Double.valueOf(value)).replaceAll("0+$", "")
                .replaceAll("\\.$", "");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        FireworkService service = this.plugin.getFireworkService();
        if (service == null) {
            return new ArrayList<String>();
        }
        String current = args.length == 0 ? "" : args[args.length - 1];
        Set<String> suggestions = new TreeSet<String>();
        if (args.length == 1) {
            suggestions.addAll(Arrays.asList(SUBCOMMANDS));
            addStyles(suggestions, service.getStyles(), "");
        } else if ("info".equalsIgnoreCase(args[0]) && args.length == 2) {
            addStyles(suggestions, service.getStyles(), current);
        } else if (isSubcommand(args[0])) {
            return new ArrayList<String>();
        } else {
            String previous = args[args.length - 2];
            if ("--world".equalsIgnoreCase(previous) || "-w".equalsIgnoreCase(previous)) {
                for (World world : Bukkit.getWorlds()) {
                    suggestions.add(world.getName());
                }
            } else if (isPaletteOption(previous)) {
                addPaletteSuggestions(suggestions, service.getSettings(), current,
                        "--fade".equalsIgnoreCase(previous));
            } else if (current.startsWith("-")) {
                suggestions.addAll(Arrays.asList(OPTIONS));
            } else if (args.length <= 4) {
                suggestions.add("~");
            }
        }
        return filterPrefix(suggestions, current);
    }

    private static boolean isSubcommand(String value) {
        for (String sub : SUBCOMMANDS) {
            if (sub.equalsIgnoreCase(value)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isPaletteOption(String value) {
        return "--colors".equalsIgnoreCase(value) || "--color".equalsIgnoreCase(value)
                || "--fade".equalsIgnoreCase(value);
    }

    private static void addStyles(Set<String> suggestions, StyleRegistry registry, String prefix) {
        for (FireworkStyle style : registry.getStyles()) {
            suggestions.add(style.getId());
            suggestions.addAll(style.getAliases());
        }
    }

    private static void addPaletteSuggestions(Set<String> suggestions, PluginSettings settings, String current,
                                              boolean fade) {
        String prefix = "";
        String tail = current;
        int comma = current.lastIndexOf(',');
        if (comma >= 0) {
            prefix = current.substring(0, comma + 1);
            tail = current.substring(comma + 1);
        }
        for (String name : PALETTE_NAMES) {
            suggestions.add(prefix + name);
        }
        if (fade) {
            suggestions.add(prefix + "none");
        }
    }

    private static List<String> filterPrefix(Set<String> candidates, String prefix) {
        String lower = prefix == null ? "" : prefix.toLowerCase(Locale.ROOT);
        List<String> result = new ArrayList<String>();
        for (String candidate : candidates) {
            if (candidate.toLowerCase(Locale.ROOT).startsWith(lower)) {
                result.add(candidate);
            }
        }
        return result;
    }
}
