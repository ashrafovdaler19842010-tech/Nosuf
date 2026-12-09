package com.example.client.modules;

import com.example.client.config.AuraConfig;
import com.example.client.rotation.NeuroRotation;
import com.example.client.util.CombatUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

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

        // Радиус АТАКИ (3 блока) - если дальше, не бьем
        if (target == null || mc.player.distanceToSqr(target) > AuraConfig.attackRange * AuraConfig.attackRange) return;

        // Вращаем камеру (целимся в центр)
        NeuroRotation.updateRotation();

        // Мгновенная проверка, что игра видит хитбокс под прицелом
        if (mc.crosshairPickEntity != target) return;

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

        // КРИТЫ (падение + кулдаун 87+)
        if (falling && !isKnockedBack && !inWater) {
            if (!critUsedThisJump && CombatUtil.isIndicatorReady()) {
                canAttack = true;
                critUsedThisJump = true;
            }
        } 
        // ВОДА (кулдаун 87+ и задержка 650-700 мс)
        else if (inWater && !isKnockedBack) {
            long delay = 650 + (long)(Math.random() * 50);
            if (currentTime - lastWaterAttackTime >= delay) {
                if (CombatUtil.isIndicatorReady()) {
                    canAttack = true;
                    lastWaterAttackTime = currentTime;
                }
            }
        }

        if (canAttack) {
            shouldClick = true;
            KillAuraClicker.click(); // 0 мс задержки
        }
        
        wasMovingUp = movingUp;
    }
}
