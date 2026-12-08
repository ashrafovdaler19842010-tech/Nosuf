package com.example.client.modules;

import com.example.client.config.AuraConfig;
import com.example.client.util.CombatUtil;
import com.example.client.rotation.RotationManager; // <-- ДОБАВЛЕН ИМПОРТ
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class KillAuraBrain {
    public static boolean shouldClick = false;
    
    private static boolean critUsedThisJump = false;
    private static boolean wasMovingUp = false;
    private static boolean isKnockedBack = false;

    public static void tick() {
        shouldClick = false;
        Minecraft mc = Minecraft.getInstance();
        
        if (mc.player == null || mc.level == null || !AuraConfig.enabled) { reset(); return; }
        if (!CombatUtil.isHoldingSword()) { reset(); return; }

        TargetManager.updateTarget();
        LivingEntity target = TargetManager.getCurrentTarget();
        
        // Проверка радиуса атаки (3 блока)
        if (target == null || mc.player.distanceToSqr(target) > AuraConfig.attackRange * AuraConfig.attackRange) { 
            reset(); return; 
        }

        RotationManager.updateRotation();

        // Строгая проверка прицела (чтобы не бить по воздуху)
        if (!isLookingAt(target)) return;

        boolean movingUp = CombatUtil.isMovingUp();
        boolean falling = CombatUtil.isFalling();
        boolean onGround = mc.player.onGround();
        boolean inWater = CombatUtil.isInWater();

        // Сброс крита при приземлении
        if (onGround) {
            critUsedThisJump = false;
        }

        // Защита от подлета от урона
        if (CombatUtil.isRecentlyHurt() && movingUp) isKnockedBack = true;
        if (falling || !movingUp) isKnockedBack = false;

        if (movingUp) {
            wasMovingUp = true;
            return; // Ждем падения
        }

        boolean canAttack = false;

        if (falling && !isKnockedBack && !inWater) {
            // КРИТ (строго 1 раз за прыжок)
            if (!critUsedThisJump && CombatUtil.isIndicatorReady()) {
                canAttack = true;
                critUsedThisJump = true;
            }
        } else if ((onGround || inWater) && !isKnockedBack) {
            // УМНЫЙ УДАР НА ЗЕМЛЕ И В ВОДЕ (без задержек, строго по индикатору)
            if (CombatUtil.isIndicatorReady()) {
                canAttack = true;
            }
        }

        if (canAttack) {
            shouldClick = true;
        }

        wasMovingUp = movingUp;
    }

    private static boolean isLookingAt(LivingEntity target) {
        Minecraft mc = Minecraft.getInstance();
        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        Vec3 targetPos = TargetManager.getClosestHitboxPoint(target, eyePos);
        Vec3 lookVec = mc.player.getViewVector(1.0f);
        Vec3 toTarget = targetPos.subtract(eyePos).normalize();
        
        // Строгий угол, чтобы кликер не бил по воздуху
        return lookVec.dot(toTarget) > 0.98; 
    }

    private static void reset() {
        shouldClick = false;
        critUsedThisJump = false;
        wasMovingUp = false;
        isKnockedBack = false;
    }
}
