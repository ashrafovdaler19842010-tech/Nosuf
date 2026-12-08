package com.example.client.modules;

import com.example.client.config.AuraConfig;
import com.example.client.util.CombatUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import java.util.Random;

public class KillAuraBrain {
    public static boolean shouldClick = false;
    private static boolean critUsedThisJump = false;
    private static boolean wasMovingUp = false;
    private static boolean isKnockedBack = false;
    private static long lastGroundAttackTime = 0;
    private static long landedTime = 0;
    private static final Random random = new Random();
    
    // Для рандомизации задержки атаки
    private static long nextAttackDelay = 0;

    public static void tick() {
        shouldClick = false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !AuraConfig.enabled) {
            reset(); return;
        }
        if (!CombatUtil.isHoldingSword()) { reset(); return; }

        TargetManager.updateTarget();
        LivingEntity target = TargetManager.getCurrentTarget();
        if (target == null || !CombatUtil.isValidTarget(target) || !CombatUtil.isTargetInRange(target)) {
            reset(); return;
        }

        com.example.client.rotation.RotationManager.updateRotation();

        // Проверка наведения с небольшим допуском
        if (!isLookingAt(target)) return;

        // --- ЛОГИКА ДВИЖЕНИЯ ---
        boolean movingUp = CombatUtil.isMovingUp();
        boolean falling = CombatUtil.isFalling();
        boolean onGround = mc.player.onGround();

        if (onGround) {
            if (wasMovingUp || falling) landedTime = System.currentTimeMillis();
            critUsedThisJump = false;
        }

        if (CombatUtil.isRecentlyHurt() && movingUp) isKnockedBack = true;
        if (falling || !movingUp) isKnockedBack = false;

        long currentTime = System.currentTimeMillis();

        if (movingUp) {
            wasMovingUp = true;
            return;
        }

        // --- ПРИНЯТИЕ РЕШЕНИЯ ОБ УДАРЕ ---
        boolean canAttack = false;

        if (falling && !isKnockedBack) {
            // КРИТ
            if (!critUsedThisJump && CombatUtil.isCritIndicatorReady()) {
                canAttack = true;
                critUsedThisJump = true;
            }
        } else if (onGround && (currentTime - landedTime > 500)) {
            // ЗЕМЛЯ
            if (currentTime - lastGroundAttackTime >= AuraConfig.groundAttackDelayMs) {
                if (CombatUtil.isGroundIndicatorReady()) {
                    canAttack = true;
                }
            }
        }

        // Добавляем рандомизацию задержки (имитация человеческой реакции)
        if (canAttack) {
            if (nextAttackDelay == 0) {
                // +/- 100мс к следующему удару
                nextAttackDelay = currentTime + (random.nextInt(200) - 100); 
            }
            if (currentTime >= nextAttackDelay) {
                // Fail Rate: 5% шанс, что "рука дрогнет" и удар не пройдет
                if (random.nextFloat() > 0.05f) {
                    shouldClick = true;
                    if (onGround) lastGroundAttackTime = currentTime;
                }
                nextAttackDelay = 0;
            }
        }

        wasMovingUp = movingUp;
    }

    private static boolean isLookingAt(LivingEntity target) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        Vec3 targetPos = TargetManager.getClosestHitboxPoint(target, eyePos);
        Vec3 lookVec = mc.player.getViewVector(1.0f);
        Vec3 toTarget = targetPos.subtract(eyePos).normalize();
        return lookVec.dot(toTarget) > 0.95;
    }

    private static void reset() {
        shouldClick = false;
        critUsedThisJump = false;
        wasMovingUp = false;
        isKnockedBack = false;
        nextAttackDelay = 0;
    }
}
