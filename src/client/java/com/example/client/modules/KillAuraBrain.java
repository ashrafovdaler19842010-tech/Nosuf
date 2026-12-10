package com.example.client.modules;

import com.example.client.config.AuraConfig;
import com.example.client.rotation.NeuroRotation;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class KillAuraBrain {
    private static boolean hasAttackedThisJump = false;

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !AuraConfig.enabled) return;

        // 1. Обновляем цель (ищем в радиусе 4.5)
        TargetManager.updateTarget();
        LivingEntity target = TargetManager.getCurrentTarget();
        if (target == null) return;

        // 2. Ротация (работает до 4.5 блоков)
        NeuroRotation.updateRotation();

        // 3. Проверяем дистанцию АТАКИ (строго 3 блока)
        if (mc.player.distanceToSqr(target) > AuraConfig.attackRange * AuraConfig.attackRange) return;

        // 4. Проверяем, смотрит ли прицел на хитбокс
        if (!isLookingAt(target)) return;

        boolean onGround = mc.player.onGround();
        boolean falling = mc.player.getDeltaMovement().y < 0;
        boolean movingUp = mc.player.getDeltaMovement().y > 0.05;

        if (onGround) hasAttackedThisJump = false;
        if (movingUp) return;

        float progress = mc.player.getAttackStrengthScale(0.5f);
        boolean ready = progress >= 0.89f && progress <= 0.93f;

        // 5. Удар (Строго 1 раз за прыжок, без Thread.sleep)
        if (falling && !hasAttackedThisJump && ready) {
            
            // Сброс спринта (если бежим)
            boolean wasSprinting = mc.player.isSprinting();
            if (wasSprinting) mc.player.setSprinting(false);

            // Бьем моментально
            KillAuraClicker.click(target);
            hasAttackedThisJump = true;

            // Возвращаем спринт
            if (wasSprinting) mc.player.setSprinting(true);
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
