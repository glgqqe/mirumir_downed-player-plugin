package com.example.downedplayer;

import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public class DownedPlayerPlugin extends JavaPlugin {
    
    private DownedPlayerManager manager;
    
    @Override
    public void onEnable() {
        manager = new DownedPlayerManager(this);
        getServer().getPluginManager().registerEvents(new DownedPlayerListener(manager), this);
        
        // Регистрируем команду для пропуска таймера
        PluginCommand skipCommand = getCommand("skip");
        if (skipCommand != null) {
            skipCommand.setExecutor(new DownedPlayerCommand(manager));
        }
        
        getLogger().info("DownedPlayer plugin has been enabled!");
    }
    
    @Override
    public void onDisable() {
        if (manager != null) {
            manager.clearAll();
        }
        getLogger().info("DownedPlayer plugin has been disabled!");
    }
    
    public DownedPlayerManager getManager() {
        return manager;
    }
}

