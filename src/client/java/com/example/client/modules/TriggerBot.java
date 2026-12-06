package com.example.client.modules;

import com.example.client.FriendSyncManager;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.effect.MobEffects;

import java.util.Random;

public class TriggerBot {
    private static final Minecraft mc = Minecraft.getInstance();
    private static final Random random = new Random();

    // === НАСТРОЙКИ (Для GUI) ===
    public static boolean enabled = false;
    public static boolean onlyCrits = true;
    public static boolean fallOneHit = true;
    public static boolean onlySword = false;
    public static boolean ignoreFriends = true;
    
    // Настройки скорости (в миллисекундах) от 0 до 5000
    public static int minDelay = 0;
    public static int maxDelay = 5000;

    // === ВНУТРЕННИЕ ПЕРЕМЕННЫЕ ===
    private static long lastAttackTime = 0;
    private static long currentDelay = 0;
    private static boolean hasHitThisFall = false;

    public static void update() {
        if (!enabled) return;
        
        if (mc.player == null || mc.level == null || mc.player.isDeadOrDying() || mc.gui.screen() != null) return;

        // 1. Проверка на цель (смотрим ли мы на игрока)
        if (!(mc.crosshairPickEntity instanceof Player target)) return;
        if (target == mc.player) return;

        // 2. Проверка на друга
        if (ignoreFriends && FriendSyncManager.isFriend(target.getName().getString())) return;

        // 3. Проверка дистанции (строго меньше 3.0)
        if (mc.player.distanceTo(target) > 2.9999f) return;

        // 4. Проверка на оружие (только меч)
        if (onlySword && !mc.player.getMainHandItem().is(ItemTags.SWORDS)) return;

        // 5. Проверка кулдауна атаки (махов)
        if (mc.player.getAttackStrengthScale(1.5F) < 0.93F) return;

        // 6. Проверка состояния в воде
        boolean isInWater = mc.player.isInWater() || mc.player.isInLava();
        
        // 7. Проверка на криты
        if (onlyCrits && !isInWater) {
            boolean isCritical = mc.player.fallDistance > 0.0F && !mc.player.onGround() 
                    && !mc.player.onClimbable() && !mc.player.isInWater() 
                    && !mc.player.hasEffect(MobEffects.BLINDNESS) && mc.player.getVehicle() == null;
            
            if (!isCritical) return;
        }

        // 8. Логика Fall One Hit (Один удар за прыжок)
        if (fallOneHit && !isInWater) {
            if (mc.player.onGround()) {
                hasHitThisFall = false;
            } else {
                if (hasHitThisFall) return; // Уже били в этом полете
            }
        }

        // 9. Проверка задержки между ударами (Рандомная скорость)
        long now = System.currentTimeMillis();
        if (now - lastAttackTime < currentDelay) return;

        // === ВЫПОЛНЕНИЕ УДАРА ===
        performAttack(target, isInWater);
    }

    private static void performAttack(Player target, boolean isInWater) {
        // Делаем реальный удар (пакет атаки)
        mc.gameMode.attack(mc.player, target);
        
        // Свайп рукой (виден всем) - ИСПРАВЛЕНО ПОД 26.3
        // Берем анимацию атаки прямо из предмета в руке
        mc.player.swing(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().getAttackAnimation(), true);

        // Обновляем тайминги
        lastAttackTime = System.currentTimeMillis();
        currentDelay = random.nextInt(maxDelay - minDelay + 1) + minDelay;

        // Если в воде — мы не бьем критами, но если FallOneHit включен, сбрасываем флаг
        if (!isInWater && fallOneHit && !mc.player.onGround()) {
            hasHitThisFall = true;
        }
    }
}
