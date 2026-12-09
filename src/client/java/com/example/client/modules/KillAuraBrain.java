package com.example.client.modules;

import com.example.client.config.AuraConfig;
import com.example.client.rotation.NeuroRotation;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class KillAuraBrain {
    private static boolean hasClickedThisJump = false;

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !AuraConfig.enabled) return;

        TargetManager.updateTarget();
        LivingEntity target = TargetManager.getCurrentTarget();

        // 1. Дистанция строго 3 блока
        if (target == null || mc.player.distanceToSqr(target) > 9.0) return;

        // 2. Вращаем камеру (возвращаем ротацию)
        NeuroRotation.updateRotation();

        // 3. Строгая проверка: смотрит ли ТВОЙ прицел прямо на хитбокс
        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        Vec3 lookVec = mc.player.getViewVector(1.0f);
        Vec3 reachVec = eyePos.add(lookVec.scale(3.0)); 
        AABB targetBox = target.getBoundingBox().inflate(0.05); // Без огромных зазоров

        // Если луч не пересекает хитбокс — удар не пройдет
        if (targetBox.clip(eyePos, reachVec).isEmpty()) return;

        // 4. Обновляем состояние прыжка
        boolean onGround = mc.player.onGround();
        boolean falling = mc.player.getDeltaMovement().y < 0 && !onGround;
        boolean movingUp = mc.player.getDeltaMovement().y > 0.05;

        if (onGround) {
            hasClickedThisJump = false; // Сбрасываем клик только при приземлении
        }

        // В воздух вверх не бьем
        if (movingUp) return;

        float progress = mc.player.getAttackStrengthScale(0.5f);
        
        // 5. ТОЛЬКО КРИТЫ: падаем + кулдаун 89-93% + еще не били в этом прыжке
        if (falling && !hasClickedThisJump) {
            if (progress >= 0.89f && progress <= 0.93f) {
                KillAuraClicker.click();
                hasClickedThisJump = true; // Блокируем повторный клик до приземления
            }
        }
    }
}
