package com.example.client.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

public class TriggerBotBrain {
    private static final Minecraft mc = Minecraft.getInstance();

    // --- Настройки ---
    public static boolean enabled = false;
    public static boolean onlyCrit = true; // По умолчанию криты включены
    public static boolean waterAttack = true; // Бить в воде

    private static long lastWaterAttack = 0;

    public static boolean isReadyToAttack() {
        if (!enabled) return false;
        // ✅ ИСПРАВЛЕНО: mc.screen -> mc.gui.screen()
        if (mc.player == null || mc.level == null || mc.gui.screen() != null) return false;

        // 1. Строгая проверка: смотрим ли мы прямо на ХИТБОКС игрока
        if (!(mc.hitResult instanceof EntityHitResult hitResult)) return false;
        if (!(hitResult.getEntity() instanceof Player target)) return false;
        if (target == mc.player) return false;

        // 2. Проверка дистанции (строго до 3 блоков)
        if (mc.player.distanceTo(target) > 3.0F) return false;

        // 3. Логика для воды (по умолчанию бьем каждые 750мс)
        if (mc.player.isInWater() || mc.player.isInLava()) {
            if (!waterAttack) return false;
            if (System.currentTimeMillis() - lastWaterAttack >= 750) {
                lastWaterAttack = System.currentTimeMillis();
                return true;
            }
            return false;
        }

        // 4. Проверка критов (если включено)
        if (onlyCrit) {
            // Бьем только если падаем (velocityY < 0) и не на земле
            if (mc.player.onGround() || mc.player.getDeltaMovement().y >= 0) {
                return false;
            }
        }

        return true;
    }
}
