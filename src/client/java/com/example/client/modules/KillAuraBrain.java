package com.example.client.modules;

import com.example.client.config.AuraConfig;
import com.example.client.rotation.NeuroRotation;
import com.example.client.util.CombatUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class KillAuraBrain {
    public static boolean shouldClick = false;

    private static boolean critUsedThisJump = false;
    private static boolean isKnockedBack = false;
    private static boolean wasMovingUp = false;
    private static long lastWaterAttackTime = 0;

    public static void tick() {
        shouldClick = false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !AuraConfig.enabled) return;

        TargetManager.updateTarget();
        LivingEntity target = TargetManager.getCurrentTarget();

        // Радиус АТАКИ (3 блока)
        if (target == null || mc.player.distanceToSqr(target) > AuraConfig.attackRange * AuraConfig.attackRange) return;

        // Вращаем камеру
        NeuroRotation.updateRotation();

        // Строгая проверка: прицел должен быть на цели (угол < 5 градусов)
        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        Vec3 targetPos = TargetManager.getClosestHitboxPoint(target, eyePos);
        Vec3 lookVec = mc.player.getViewVector(1.0f);
        Vec3 toTarget = targetPos.subtract(eyePos).normalize();

        if (lookVec.dot(toTarget) < 0.995) return; 

        boolean movingUp = CombatUtil.isMovingUp();
        boolean falling = CombatUtil.isFalling();
        boolean onGround = mc.player.onGround();
        boolean inWater = CombatUtil.isInWater();
        long currentTime = System.currentTimeMillis();

        if (onGround) critUsedThisJump = false;

        if (CombatUtil.isRecentlyHurt() && movingUp) isKnockedBack = true;
        if (falling || !movingUp) isKnockedBack = false;

        if (movingUp) { wasMovingUp = true; return; }

        boolean canAttack = false;

        // Криты в падении
        if (falling && !isKnockedBack && !inWater) {
            if (!critUsedThisJump && CombatUtil.isIndicatorReady()) {
                canAttack = true;
                critUsedThisJump = true;
            }
        } else if (inWater && !isKnockedBack) {
            long delay = 650 + (long)(Math.random() * 50);
            if (currentTime - lastWaterAttackTime >= delay) {
                if (CombatUtil.isIndicatorReady()) {
                    canAttack = true;
                    lastWaterAttackTime = currentTime;
                }
            }
        }

        if (canAttack) shouldClick = true;
        wasMovingUp = movingUp;
    }
}
