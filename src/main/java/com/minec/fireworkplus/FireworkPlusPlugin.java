package com.minec.fireworkplus;

import com.minec.fireworkplus.bukkit.FireworkService;
import com.minec.fireworkplus.bukkit.NmsPacketSender;
import com.minec.fireworkplus.command.FireworkCommand;
import com.minec.fireworkplus.config.PluginSettings;
import com.minec.fireworkplus.config.StyleLoader;
import com.minec.fireworkplus.style.StyleRegistry;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.logging.Level;

/**
 * FireworkPlus: Java Edition 1.20.1 firework effects for Paper/Spigot 1.12.2.
 */
public final class FireworkPlusPlugin extends JavaPlugin {

    private FireworkService service;

    @Override
    public void onEnable() {
        this.saveDefaultConfig();
        PluginSettings settings = PluginSettings.load(this.getConfig(), this.getLogger());
        StyleRegistry styles = StyleLoader.load(this.getConfig(), settings, this.getLogger());

        NmsPacketSender packets;
        try {
            packets = NmsPacketSender.create(this.getLogger());
        } catch (Throwable throwable) {
            this.getLogger().log(Level.SEVERE,
                    "无法初始化 1.12.2 NMS 粒子发包器；FireworkPlus 仅支持 Paper/Spigot 1.12.2", throwable);
            this.getServer().getPluginManager().disablePlugin(this);
            return;
        }

        PluginCommand command = this.getCommand("firework");
        if (command == null) {
            this.getLogger().severe("plugin.yml 中没有注册 /firework 命令");
            this.getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.service = new FireworkService(this, packets, settings, styles);
        FireworkCommand executor = new FireworkCommand(this);
        command.setExecutor(executor);
        command.setTabCompleter(executor);
        this.getLogger().info("FireworkPlus 已启用，共 " + styles.size() + " 种烟花样式。");
    }

    @Override
    public void onDisable() {
        if (this.service != null) {
            this.service.shutdown();
            this.service = null;
        }
        this.getLogger().info("FireworkPlus 已卸载，进行中的烟花已停止。");
    }

    public FireworkService getFireworkService() {
        return this.service;
    }
}
