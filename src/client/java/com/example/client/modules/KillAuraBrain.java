package com.example.client.modules;

import com.example.client.config.AuraConfig;
import com.example.client.rotation.NeuroRotation;
import com.example.client.util.CombatUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class KillAuraBrain {
    private static boolean critUsedThisJump = false;
    private static boolean isKnockedBack = false;
    private static boolean wasMovingUp = false;
    private static long lastWaterAttackTime = 0;

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !AuraConfig.enabled) return;

        TargetManager.updateTarget();
        LivingEntity target = TargetManager.getCurrentTarget();

        // Радиус АТАКИ (3 блока)
        if (target == null || mc.player.distanceToSqr(target) > AuraConfig.attackRange * AuraConfig.attackRange) return;

        // Вращаем камеру
        NeuroRotation.updateRotation();

        // МГНОВЕННЫЙ РЕЙКАСТ: проверяем, пересекает ли луч взгляда хитбокс
        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        Vec3 lookVec = mc.player.getViewVector(1.0f);
        Vec3 reachVec = eyePos.add(lookVec.scale(AuraConfig.attackRange + 0.5)); 
        AABB targetBox = target.getBoundingBox().inflate(0.15); // Погрешность

        if (targetBox.clip(eyePos, reachVec).isEmpty()) return;

        boolean movingUp = CombatUtil.isMovingUp();
        boolean falling = CombatUtil.isFalling();
        boolean onGround = mc.player.onGround();
        boolean inWater = CombatUtil.isInWater();
        long currentTime = System.currentTimeMillis();

        if (onGround) critUsedThisJump = false;

        if (CombatUtil.isRecentlyHurt() && movingUp) isKnockedBack = true;
        if (falling || !movingUp) isKnockedBack = false;

        if (movingUp) { wasMovingUp = true; return; }

        float progress = mc.player.getAttackStrengthScale(0.5f);
        boolean indicatorReady = progress >= 0.89f && progress <= 0.93f;

        boolean canAttack = false;

        // КРИТЫ: Падение + кулдаун строго 89-93%
        if (falling && !isKnockedBack && !inWater) {
            if (!critUsedThisJump && indicatorReady) {
                canAttack = true;
                critUsedThisJump = true;
            }
        } 
        // ВОДА: Кулдаун 89-93% + задержка 650 мс
        else if (inWater && !isKnockedBack) {
            long delay = 650;
            if (currentTime - lastWaterAttackTime >= delay && indicatorReady) {
                canAttack = true;
                lastWaterAttackTime = currentTime;
            }
        }

        if (canAttack) {
            // Микро-задержка 5-10 мс
            try {
                Thread.sleep(5 + (long)(Math.random() * 5)); 
            } catch (InterruptedException ignored) {}
            
            KillAuraClicker.click(); 
        }
        
        wasMovingUp = movingUp;
    }
}
