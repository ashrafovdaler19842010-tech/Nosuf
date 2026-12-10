package com.example.client.modules;

import com.example.client.config.AuraConfig;
import com.example.client.rotation.NeuroRotation;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class KillAuraBrain {
    private static boolean hasAttackedThisJump = false;
    private static long pendingAttackTime = 0;

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !AuraConfig.enabled) return;

        TargetManager.updateTarget();
        LivingEntity target = TargetManager.getCurrentTarget();
        if (target == null) return;

        // Ротация (до 4.5 блоков)
        NeuroRotation.updateRotation();

        // Если прицел ушел с хитбокса, сбрасываем таймер
        if (!isLookingAt(target)) {
            pendingAttackTime = 0;
            return;
        }

        // Дистанция АТАКИ (строго 3 блока)
        if (mc.player.distanceToSqr(target) > AuraConfig.attackRange * AuraConfig.attackRange) {
            pendingAttackTime = 0;
            return;
        }

        boolean onGround = mc.player.onGround();
        boolean falling = mc.player.getDeltaMovement().y < 0;
        boolean movingUp = mc.player.getDeltaMovement().y > 0.05;

        if (onGround) {
            hasAttackedThisJump = false;
            pendingAttackTime = 0;
        }
        if (movingUp) {
            pendingAttackTime = 0;
            return;
        }

        float progress = mc.player.getAttackStrengthScale(0.5f);
        boolean ready = progress >= 0.89f && progress <= 0.93f;

        // --- ЛОГИКА УДАРА С РАНДОМОМ 1-10 МС ---
        if (falling && !hasAttackedThisJump && ready) {
            if (pendingAttackTime == 0) {
                // Условия совпали. Ставим таймер.
                pendingAttackTime = System.currentTimeMillis() + 1 + (long)(Math.random() * 9);
                
                // Сбрасываем спринт (обход античита)
                if (mc.player.isSprinting()) mc.player.setSprinting(false);
            } else if (System.currentTimeMillis() >= pendingAttackTime) {
                // Время вышло, проверяем прицел еще раз и бьем
                if (isLookingAt(target)) {
                    KillAuraClicker.click(target);
                    hasAttackedThisJump = true; 
                }
                pendingAttackTime = 0;
                // Возвращаем спринт (по желанию можно не возвращать до приземления)
                mc.player.setSprinting(true);
            }
        } else {
            pendingAttackTime = 0;
        }
    }

    private static boolean isLookingAt(LivingEntity target) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        Vec3 lookVec = mc.player.calculateViewVector(mc.player.getXRot(), mc.player.getYRot());
        Vec3 reachVec = eyePos.add(lookVec.scale(AuraConfig.attackRange));
        AABB targetBox = target.getBoundingBox().inflate(0.1);
        return !targetBox.clip(eyePos, reachVec).isEmpty();
    }
}
