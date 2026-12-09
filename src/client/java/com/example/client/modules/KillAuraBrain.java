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

        TargetManager.updateTarget();
        LivingEntity target = TargetManager.getCurrentTarget();

        if (target == null || mc.player.distanceToSqr(target) > AuraConfig.attackRange * AuraConfig.attackRange) return;

        NeuroRotation.updateRotation();

        if (!isLookingAt(target)) return;

        boolean onGround = mc.player.onGround();
        boolean falling = mc.player.getDeltaMovement().y < 0;
        boolean movingUp = mc.player.getDeltaMovement().y > 0.05;

        if (onGround) hasAttackedThisJump = false;
        if (movingUp) return;

        float progress = mc.player.getAttackStrengthScale(0.5f);
        boolean ready = progress >= AuraConfig.attackMinIndicator && progress <= AuraConfig.attackMaxIndicator;

        if (falling && !hasAttackedThisJump && ready) {
            
            // Сброс спринта для обхода FunTime
            boolean wasSprinting = mc.player.isSprinting();
            if (wasSprinting) mc.player.setSprinting(false);

            // Задержка 1-10 мс
            long delay = 1 + (long)(Math.random() * 9);
            long start = System.currentTimeMillis();
            boolean success = false;
            
            while (System.currentTimeMillis() - start < delay) {
                if (!isLookingAt(target)) break; // Проверка каждый мс
                success = true;
                try { Thread.sleep(1); } catch (InterruptedException ignored) {}
            }

            if (success && isLookingAt(target)) {
                KillAuraClicker.click(target);
                hasAttackedThisJump = true;
            }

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
