package com.example.downedplayer;

import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;

import java.util.ArrayList;
import java.util.List;

public class DownedPlayerData {
    private final List<ItemStack> inventory;
    private final List<ItemStack> armor;
    private final ItemStack itemInMainHand;
    private final ItemStack itemInOffHand;
    private final int experience;
    
    public DownedPlayerData(PlayerInventory inv, int exp) {
        this.inventory = new ArrayList<>();
        this.armor = new ArrayList<>();
        
        // Сохраняем содержимое инвентаря
        for (ItemStack item : inv.getContents()) {
            if (item != null) {
                inventory.add(item.clone());
            } else {
                inventory.add(null);
            }
        }
        
        // Сохраняем броню
        for (ItemStack item : inv.getArmorContents()) {
            if (item != null) {
                armor.add(item.clone());
            } else {
                armor.add(null);
            }
        }
        
        // Сохраняем предметы в руках
        this.itemInMainHand = inv.getItemInMainHand() != null ? inv.getItemInMainHand().clone() : null;
        this.itemInOffHand = inv.getItemInOffHand() != null ? inv.getItemInOffHand().clone() : null;
        
        this.experience = exp;
    }
    
    public List<ItemStack> getInventory() {
        return inventory;
    }
    
    public List<ItemStack> getArmor() {
        return armor;
    }
    
    public ItemStack getItemInMainHand() {
        return itemInMainHand;
    }
    
    public ItemStack getItemInOffHand() {
        return itemInOffHand;
    }
    
    public int getExperience() {
        return experience;
    }
}

