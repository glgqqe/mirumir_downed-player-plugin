package com.example.downedplayer;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class DownedPlayerCommand implements CommandExecutor {
    
    private final DownedPlayerManager manager;
    
    public DownedPlayerCommand(DownedPlayerManager manager) {
        this.manager = manager;
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (command.getName().equalsIgnoreCase("skip")) {
            if (!(sender instanceof Player)) {
                sender.sendMessage("Эта команда доступна только игрокам!");
                return true;
            }
            
            Player player = (Player) sender;
            if (manager.isDowned(player)) {
                manager.skipTimer(player);
                return true;
            } else {
                player.sendMessage("Вы не находитесь в состоянии нокаута!");
                return true;
            }
        }
        return false;
    }
}

