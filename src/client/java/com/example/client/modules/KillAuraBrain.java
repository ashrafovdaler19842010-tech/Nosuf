package com.example.client.modules;

import com.example.client.config.AuraConfig;
import com.example.client.rotation.NeuroRotation;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class KillAuraBrain {
    private static boolean hasAttackedThisJump = false;
    private static long pendingAttackTime = 0; // Таймер для 1-10 мс

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !AuraConfig.enabled) return;

        TargetManager.updateTarget();
        LivingEntity target = TargetManager.getCurrentTarget();
        if (target == null) return;

        // Ротация работает до 4.5 блоков
        NeuroRotation.updateRotation();

        // Если прицел ушел с хитбокса, отменяем таймер и ждем
        if (!isLookingAt(target)) {
            pendingAttackTime = 0;
            return;
        }

        // Проверяем дистанцию АТАКИ (3 блока)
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

        // --- ЛОГИКА РАНДОМНОЙ ЗАДЕРЖКИ 1-10 МС ---
        if (falling && !hasAttackedThisJump && ready) {
            if (pendingAttackTime == 0) {
                // Условия совпали. Ставим таймер на 1-10 мс.
                // НЕ используем Thread.sleep, чтобы не лагала игра!
                pendingAttackTime = System.currentTimeMillis() + 1 + (long)(Math.random() * 9);
                
                // Сбрасываем спринт для обхода античита
                if (mc.player.isSprinting()) {
                    mc.player.setSprinting(false);
                }
            } else if (System.currentTimeMillis() >= pendingAttackTime) {
                // Таймер истек. Проверяем, что прицел не ушел за эти миллисекунды.
                if (isLookingAt(target)) {
                    KillAuraClicker.click(target);
                    hasAttackedThisJump = true; // Блокируем удар до приземления
                }
                
                pendingAttackTime = 0;
                // Возвращаем спринт (если нужно) или оставляем выключенным до приземления
                if (!mc.player.isSprinting()) {
                    mc.player.setSprinting(true);
                }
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
