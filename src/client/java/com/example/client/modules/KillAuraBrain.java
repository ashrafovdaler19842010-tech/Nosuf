package com.example.client.modules;

import com.example.client.config.AuraConfig;
import com.example.client.rotation.NeuroRotation;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

public class KillAuraBrain {
    private static boolean hasClickedThisJump = false;
    private static long lastAttackTime = 0;
    private static long clickDelayTimer = 0;

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !AuraConfig.enabled) return;

        TargetManager.updateTarget();
        LivingEntity target = TargetManager.getCurrentTarget();

        // 1. Дистанция строго 3 блока
        if (target == null || mc.player.distanceToSqr(target) > 9.0) return;

        // 2. Ротация ведет камеру
        NeuroRotation.updateRotation();

        // 3. Проверка прицела самой игрой (если прицел не на игроке - отмена)
        if (mc.crosshairPickEntity != target) return;

        // 4. Состояние прыжка
        boolean onGround = mc.player.onGround();
        boolean falling = mc.player.getDeltaMovement().y < 0 && !onGround;
        boolean movingUp = mc.player.getDeltaMovement().y > 0.05;

        if (onGround) {
            // Сбрасываем флаг ТОЛЬКО при приземлении
            hasClickedThisJump = false;
        }

        // Если летим вверх (прыжок) - ничего не делаем
        if (movingUp) return;

        float progress = mc.player.getAttackStrengthScale(0.5f);
        // Строго 89-93%
        boolean indicatorReady = progress >= 0.89f && progress <= 0.93f;
        
        long currentTime = System.currentTimeMillis();

        // 5. ЛОГИКА УДАРА
        // Только если падаем, кулдаун готов и мы ЕЩЕ НЕ БИЛИ в этом прыжке
        if (falling && !hasClickedThisJump && indicatorReady) {
            
            // Защита от 20 CPS (глобальный кулдаун 450 мс между ударами)
            if (currentTime - lastAttackTime > 450) {
                
                // 5-10 мс задержки (имитация человеческой реакции)
                if (clickDelayTimer == 0) {
                    clickDelayTimer = currentTime + 5 + (long)(Math.random() * 5);
                } else if (currentTime >= clickDelayTimer) {
                    
                    // БЬЕМ
                    KillAuraClicker.click();
                    
                    // Блокируем удар до приземления и ставим таймер
                    hasClickedThisJump = true; 
                    lastAttackTime = currentTime;
                    clickDelayTimer = 0;
                }
            }
        } else {
            clickDelayTimer = 0;
        }
    }
}
