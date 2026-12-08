package com.example.client.util;

import com.example.client.config.AuraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.SwordItem;

public class CombatUtil {

    // --- Проверка: в руке меч (если включён onlySword) ---
    public static boolean isHoldingSword() {
        if (!AuraConfig.onlySword) return true;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        return mc.player.getMainHandItem().getItem() instanceof SwordItem;
    }

    // --- Индикатор атаки в окне крита (89% – 93%) ---
    public static boolean isCritIndicatorReady() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        float progress = mc.player.getAttackStrengthScale(0.5f);
        return progress >= AuraConfig.critMinIndicator && progress <= AuraConfig.critMaxIndicator;
    }

    // --- Индикатор атаки в окне земли (95% – 100%) ---
    public static boolean isGroundIndicatorReady() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        float progress = mc.player.getAttackStrengthScale(0.5f);
        return progress >= AuraConfig.groundMinIndicator && progress <= AuraConfig.groundMaxIndicator;
    }

    // --- Игрок падает (для крита) ---
    public static boolean isFalling() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        // motionY < 0 и есть накопленная дистанция падения
        return mc.player.getDeltaMovement().y < 0 && mc.player.fallDistance > 0;
    }

    // --- Игрок летит вверх (прыжок или подлёт от урона) ---
    public static boolean isMovingUp() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        return mc.player.getDeltaMovement().y > 0.05;
    }

    // --- Недавно получен урон (защита от ложного крита) ---
    public static boolean isRecentlyHurt() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        return mc.player.hurtTime > 0;
    }

    // --- Цель в радиусе атаки (3.0 – 3.6 блока) ---
    public static boolean isTargetInRange(LivingEntity target) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || target == null) return false;
        double distSq = mc.player.distanceToSqr(target);
        return distSq <= 3.6 * 3.6; // чуть расширенный лимит, как в обходах
    }

    // --- Цель — игрок и не друг ---
    public static boolean isValidTarget(LivingEntity target) {
        if (target == null || !(target instanceof Player player)) return false;
        if (target == Minecraft.getInstance().player) return false;
        if (!target.isAlive()) return false;
        return !AuraConfig.isFriend(player.getName().getString());
    }
}
