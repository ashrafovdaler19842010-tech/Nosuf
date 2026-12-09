package com.example.client.modules;

import com.example.client.config.AuraConfig;
import com.example.client.util.CombatUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class KillAuraBrain {
    private static boolean critUsedThisJump = false;

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !AuraConfig.enabled) return;

        TargetManager.updateTarget();
        LivingEntity target = TargetManager.getCurrentTarget();

        // 1. Дистанция строго 3 блока
        if (target == null || mc.player.distanceToSqr(target) > 9.0) return;

        // 2. Проверка: смотришь ли ТЫ САМ на хитбокс игрока (Рейкаст)
        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        Vec3 lookVec = mc.player.getViewVector(1.0f);
        Vec3 reachVec = eyePos.add(lookVec.scale(3.0)); 
        AABB targetBox = target.getBoundingBox().inflate(0.1);

        // Если твой прицел не на игроке — ничего не делаем
        if (targetBox.clip(eyePos, reachVec).isEmpty()) return;

        // Обновляем состояние прыжка
        if (mc.player.onGround()) {
            critUsedThisJump = false;
        }

        boolean movingUp = mc.player.getDeltaMovement().y > 0.05;
        boolean falling = mc.player.getDeltaMovement().y < 0 && !mc.player.onGround();
        boolean inWater = mc.player.isInWater() || mc.player.isSwimming();

        // В воздухе вверх не бьем
        if (movingUp) return;

        float progress = mc.player.getAttackStrengthScale(0.5f);
        // 3. Кулдаун строго 89-93%
        boolean indicatorReady = progress >= 0.89f && progress <= 0.93f;

        // 4. Логика ударов
        if (inWater) {
            // В воде бьем просто по кулдауну
            if (indicatorReady) {
                KillAuraClicker.click();
            }
        } else if (falling) {
            // В падении бьем по кулдауну, строго 1 раз за прыжок
            if (!critUsedThisJump && indicatorReady) {
                KillAuraClicker.click();
                critUsedThisJump = true;
            }
        }
    }
}
