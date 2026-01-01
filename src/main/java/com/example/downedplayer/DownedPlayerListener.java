package com.example.downedplayer;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public class DownedPlayerListener implements Listener {
    
    private final DownedPlayerManager manager;
    
    public DownedPlayerListener(DownedPlayerManager manager) {
        this.manager = manager;
    }
    
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player)) {
            return;
        }
        
        Player player = (Player) event.getEntity();
        
        // Проверяем, не находится ли игрок уже в downed состоянии
        if (manager.isDowned(player)) {
            // Если игрок уже в downed состоянии, отменяем весь урон
            event.setCancelled(true);
            return;
        }
        
        // Проверяем, будет ли урон смертельным
        double finalDamage = event.getFinalDamage();
        double healthAfter = player.getHealth() - finalDamage;
        
        if (healthAfter <= 0) {
            // Это смертельный урон - отменяем его и переводим игрока в downed состояние
            event.setCancelled(true);
            
            // Сохраняем копию инвентаря и опыта на случай финальной смерти
            DownedPlayerData data = new DownedPlayerData(
                player.getInventory(),
                player.getTotalExperience()
            );
            
            // Делаем игрока "downed" (не показываем экран смерти)
            setupDownedState(player);
            
            // Запускаем таймер с сохраненными данными
            manager.setDowned(player, data);
        }
    }
    
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        
        // Если игрок в downed состоянии, отменяем стандартную смерть
        // (это событие не должно сработать, так как мы отменяем урон в onEntityDamage,
        // но на всякий случай обрабатываем)
        if (manager.isDowned(player)) {
            event.setCancelled(true);
            event.setKeepInventory(true);
            event.setKeepLevel(true);
            event.getDrops().clear();
            event.setDroppedExp(0);
        }
    }
    
    private void setupDownedState(Player player) {
        // Устанавливаем очень мало здоровья (0.5 сердца = 1 HP)
        player.setHealth(1.0);
        
        // Устанавливаем позу лежа (используем SWIMMING для эффекта лежа на животе)
        // SLEEPING работает только на кровати, поэтому используем SWIMMING
        try {
            player.setPose(Pose.SWIMMING);
        } catch (Exception e) {
            // Если не поддерживается, используем приседание как запасной вариант
            player.setSneaking(true);
        }
        
        // Делаем игрока неуязвимым на время downed состояния (чтобы не умер от урона)
        player.setInvulnerable(true);
        
        // Добавляем эффекты
        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, Integer.MAX_VALUE, 255, false, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, Integer.MAX_VALUE, 1, false, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.GLOWING, Integer.MAX_VALUE, 1, false, false));
        // Эффект иссушения для черных сердечек
        player.addPotionEffect(new PotionEffect(PotionEffectType.WITHER, Integer.MAX_VALUE, 0, false, false));
        
        // Отключаем коллизии, чтобы другие игроки могли подойти близко
        player.setCollidable(false);
        
        // Отключаем полет, если игрок летал
        player.setAllowFlight(false);
        player.setFlying(false);
    }
    
    @EventHandler
    public void onPlayerInteractEntity(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof Player)) {
            return;
        }
        
        Player interactor = event.getPlayer();
        Player target = (Player) event.getRightClicked();
        
        // Проверяем, является ли цель "downed" игроком
        if (manager.isDowned(target)) {
            // Восстанавливаем игрока
            reviveDownedPlayer(target);
            interactor.sendMessage("Вы подняли игрока " + target.getName() + "!");
            target.sendMessage("Игрок " + interactor.getName() + " поднял вас!");
            event.setCancelled(true);
        }
    }
    
    @EventHandler
    public void onPlayerMove(PlayerMoveEvent event) {
        Player player = event.getPlayer();
        
        // Если игрок в состоянии downed, не даем ему двигаться
        if (manager.isDowned(player)) {
            Location from = event.getFrom();
            Location to = event.getTo();
            
            // Разрешаем только поворот головы и небольшие движения (для реалистичности)
            if (to != null && (from.getX() != to.getX() || from.getZ() != to.getZ())) {
                // Возвращаем игрока на место, но сохраняем поворот
                Location newLocation = from.clone();
                newLocation.setYaw(to.getYaw());
                newLocation.setPitch(to.getPitch());
                event.setTo(newLocation);
            }
        }
    }
    
    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        if (manager.isDowned(player)) {
            // Если игрок вышел во время downed состояния, убиваем его
            manager.killPlayer(player);
        }
    }
    
    private void reviveDownedPlayer(Player player) {
        // Убираем downed состояние
        manager.revivePlayer(player);
        
        // Снимаем эффекты
        player.removePotionEffect(PotionEffectType.SLOWNESS);
        player.removePotionEffect(PotionEffectType.BLINDNESS);
        player.removePotionEffect(PotionEffectType.GLOWING);
        player.removePotionEffect(PotionEffectType.WITHER);
        
        // Возвращаем нормальное состояние
        try {
            player.setPose(Pose.STANDING);
        } catch (Exception e) {
            player.setSneaking(false);
        }
        player.setInvulnerable(false);
        player.setCollidable(true);
    }
}

