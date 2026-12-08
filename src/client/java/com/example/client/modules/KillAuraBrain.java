package com.example.client.modules;

import com.example.client.config.AuraConfig;
import com.example.client.util.CombatUtil;
import com.example.client.rotation.RotationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class KillAuraBrain {
    public static boolean shouldClick = false;
    
    private static boolean critUsedThisJump = false;
    private static boolean isKnockedBack = false;
    private static boolean wasMovingUp = false;
    private static long landedTime = 0;

    public static void tick() {
        shouldClick = false;
        Minecraft mc = Minecraft.getInstance();
        
        if (mc.player == null || !AuraConfig.enabled) return;
        if (!CombatUtil.isHoldingSword()) return;

        TargetManager.updateTarget();
        LivingEntity target = TargetManager.getCurrentTarget();
        
        // Радиус удара 3 блока
        if (target == null || mc.player.distanceToSqr(target) > AuraConfig.attackRange * AuraConfig.attackRange) return;

        RotationManager.updateRotation();

        // Проверяем, наведен ли прицел на цель
        if (!isAimedAt(target)) return;

        boolean movingUp = CombatUtil.isMovingUp();
        boolean falling = CombatUtil.isFalling();
        boolean onGround = mc.player.onGround();
        boolean inWater = CombatUtil.isInWater();
        long currentTime = System.currentTimeMillis();

        if (onGround) {
            // Таймер 500мс запускается только при приземлении
            if (wasMovingUp && !isKnockedBack) {
                landedTime = currentTime;
            }
            critUsedThisJump = false;
        }

        // Защита от подлета от урона
        if (CombatUtil.isRecentlyHurt() && movingUp) isKnockedBack = true;
        if (falling || !movingUp) isKnockedBack = false;

        if (movingUp) {
            wasMovingUp = true;
            return; // В воздухе не бьем
        }

        boolean canAttack = false;

        if (falling && !isKnockedBack && !inWater) {
            // 1. КРИТ (в падении) - бьет 1 раз за прыжок
            if (!critUsedThisJump && CombatUtil.isIndicatorReady()) {
                canAttack = true;
                critUsedThisJump = true;
            }
        } else if ((onGround || inWater) && !isKnockedBack) {
            // 2. ЗЕМЛЯ/ВОДА - бьет только если прошло 500мс с приземления
            if (currentTime - landedTime > 500) {
                if (CombatUtil.isIndicatorReady()) {
                    canAttack = true;
                }
            }
        }

        if (canAttack) shouldClick = true;
        
        wasMovingUp = movingUp;
    }

    private static boolean isAimedAt(LivingEntity target) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        Vec3 targetPos = TargetManager.getClosestHitboxPoint(target, eyePos);
        Vec3 lookVec = mc.player.getViewVector(1.0f);
        Vec3 toTarget = targetPos.subtract(eyePos).normalize();
        
        return lookVec.dot(toTarget) > 0.978;
    }
}
