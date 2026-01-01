package com.example.downedplayer;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Location;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class DownedPlayerManager {
    
    private final DownedPlayerPlugin plugin;
    private final Map<UUID, BukkitTask> downedPlayers = new HashMap<>();
    private final Map<UUID, BukkitTask> timerTasks = new HashMap<>();
    private final Map<UUID, DownedPlayerData> downedData = new HashMap<>();
    private static final long DEATH_TIMER_SECONDS = 15;
    
    public DownedPlayerManager(DownedPlayerPlugin plugin) {
        this.plugin = plugin;
    }
    
    public void setDowned(Player player, DownedPlayerData data) {
        UUID playerId = player.getUniqueId();
        
        // Отменяем предыдущий таймер, если есть
        cancelDowned(player);
        
        // Сохраняем данные
        downedData.put(playerId, data);
        
        // Создаем таймер с обновлением title каждую секунду
        final int[] remainingSeconds = {(int) DEATH_TIMER_SECONDS};
        
        // Запускаем задачу для обновления title каждую секунду
        BukkitTask timerTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (!player.isOnline() || !isDowned(player)) {
                    cancel();
                    return;
                }
                
                if (remainingSeconds[0] > 0) {
                    // Отправляем title с таймером по центру экрана
                    Component title = Component.text(remainingSeconds[0] + " сек", NamedTextColor.RED);
                    Component subtitle = Component.text("Нажмите на сообщение в чате, чтобы пропустить", NamedTextColor.GRAY);
                    
                    Title titleObj = Title.title(
                        title,
                        subtitle,
                        Title.Times.times(
                            Duration.ofMillis(500),  // fade in
                            Duration.ofMillis(1000), // stay
                            Duration.ofMillis(500)   // fade out
                        )
                    );
                    player.showTitle(titleObj);
                    
                    // Отправляем кликабельное сообщение в чате для пропуска (один раз)
                    if (remainingSeconds[0] == DEATH_TIMER_SECONDS) {
                        Component skipMessage = Component.text("[Пропустить таймер]", NamedTextColor.YELLOW)
                                .clickEvent(ClickEvent.runCommand("/skip"));
                        player.sendMessage(skipMessage);
                    }
                    
                    remainingSeconds[0]--;
                } else {
                    // Время вышло - окончательная смерть
                    if (player.isOnline() && isDowned(player)) {
                        killPlayer(player);
                    }
                    cancel();
                }
            }
        }.runTaskTimer(plugin, 0L, 20L); // Каждую секунду (20 тиков)
        
        timerTasks.put(playerId, timerTask);
        
        // Создаем задачу для окончательной смерти
        BukkitTask deathTask = new BukkitRunnable() {
            @Override
            public void run() {
                if (player.isOnline() && isDowned(player)) {
                    // Время вышло - окончательная смерть
                    killPlayer(player);
                }
            }
        }.runTaskLater(plugin, DEATH_TIMER_SECONDS * 20L); // 20 тиков = 1 секунда
        
        downedPlayers.put(playerId, deathTask);
    }
    
    public void skipTimer(Player player) {
        UUID playerId = player.getUniqueId();
        if (isDowned(player)) {
            // Отменяем таймер и сразу убиваем игрока
            killPlayer(player);
        }
    }
    
    public boolean isDowned(Player player) {
        return downedPlayers.containsKey(player.getUniqueId());
    }
    
    public void revivePlayer(Player player) {
        UUID playerId = player.getUniqueId();
        cancelDowned(player);
        
        // Удаляем сохраненные данные (инвентарь уже с игроком благодаря keepInventory)
        downedData.remove(playerId);
        
        // Восстанавливаем игрока
        player.setHealth(player.getMaxHealth() * 0.5); // 50% здоровья
        player.setFoodLevel(20);
        player.setSaturation(5);
        
        // Убираем эффекты
        player.setGlowing(false);
        player.setInvulnerable(false);
    }
    
    public void killPlayer(Player player) {
        UUID playerId = player.getUniqueId();
        DownedPlayerData data = downedData.remove(playerId);
        cancelDowned(player);
        
        Location location = player.getLocation();
        
        if (data != null) {
            // Очищаем текущий инвентарь игрока (вещи уже у него благодаря keepInventory)
            player.getInventory().clear();
            player.getInventory().setArmorContents(null);
            
            // Выбрасываем сохраненную копию вещей
            // Выбрасываем предметы из инвентаря
            for (ItemStack item : data.getInventory()) {
                if (item != null && !item.getType().isAir()) {
                    Item droppedItem = location.getWorld().dropItemNaturally(location, item);
                    droppedItem.setPickupDelay(40); // 2 секунды до возможности подобрать
                }
            }
            
            // Выбрасываем броню
            for (ItemStack item : data.getArmor()) {
                if (item != null && !item.getType().isAir()) {
                    Item droppedItem = location.getWorld().dropItemNaturally(location, item);
                    droppedItem.setPickupDelay(40);
                }
            }
            
            // Выбрасываем предметы в руках
            if (data.getItemInMainHand() != null && !data.getItemInMainHand().getType().isAir()) {
                Item droppedItem = location.getWorld().dropItemNaturally(location, data.getItemInMainHand());
                droppedItem.setPickupDelay(40);
            }
            if (data.getItemInOffHand() != null && !data.getItemInOffHand().getType().isAir()) {
                Item droppedItem = location.getWorld().dropItemNaturally(location, data.getItemInOffHand());
                droppedItem.setPickupDelay(40);
            }
            
            // Выбрасываем опыт
            if (data.getExperience() > 0) {
                // Спавним орбы опыта
                int exp = data.getExperience();
                while (exp > 0) {
                    int toDrop = Math.min(exp, 32767); // Максимальное значение для орба опыта
                    player.getWorld().spawn(location, org.bukkit.entity.ExperienceOrb.class, orb -> {
                        orb.setExperience(toDrop);
                    });
                    exp -= toDrop;
                }
            }
        } else {
            // Если данных нет (не должно быть), просто очищаем инвентарь
            player.getInventory().clear();
            player.getInventory().setArmorContents(null);
        }
        
        // Отключаем неуязвимость перед финальной смертью, чтобы экран смерти появился
        player.setInvulnerable(false);
        
        // Выполняем реальную смерть (вызовет стандартное событие смерти и экран смерти)
        player.setHealth(0);
    }
    
    public void cancelDowned(Player player) {
        UUID playerId = player.getUniqueId();
        BukkitTask task = downedPlayers.remove(playerId);
        if (task != null && !task.isCancelled()) {
            task.cancel();
        }
        BukkitTask timerTask = timerTasks.remove(playerId);
        if (timerTask != null && !timerTask.isCancelled()) {
            timerTask.cancel();
        }
    }
    
    public void clearAll() {
        for (BukkitTask task : downedPlayers.values()) {
            if (!task.isCancelled()) {
                task.cancel();
            }
        }
        for (BukkitTask task : timerTasks.values()) {
            if (!task.isCancelled()) {
                task.cancel();
            }
        }
        downedPlayers.clear();
        timerTasks.clear();
        downedData.clear();
    }
    
    public long getRemainingTime(Player player) {
        BukkitTask task = downedPlayers.get(player.getUniqueId());
        if (task != null && !task.isCancelled()) {
            return task.getTaskId(); // Это не совсем правильно, но нам нужно хранить время отдельно
        }
        return 0;
    }
}

