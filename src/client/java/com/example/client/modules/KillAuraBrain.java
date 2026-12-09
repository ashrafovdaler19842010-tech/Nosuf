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
    private static long clickDelayTimer = 0;

    public static void tick() {
        shouldClick = false;
        // Отпускаем ЛКМ, если зажали в прошлом тике
        KillAuraClicker.releaseClick();

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !AuraConfig.enabled) return;

        TargetManager.updateTarget();
        LivingEntity target = TargetManager.getCurrentTarget();

        // Радиус АТАКИ (3 блока)
        if (target == null || mc.player.distanceToSqr(target) > AuraConfig.attackRange * AuraConfig.attackRange) return;

        NeuroRotation.updateRotation();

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

        boolean conditionsMet = false;

        if (falling && !isKnockedBack && !inWater) {
            if (!critUsedThisJump && CombatUtil.isIndicatorReady()) {
                conditionsMet = true;
            }
        } else if (inWater && !isKnockedBack) {
            long delay = 650 + (long)(Math.random() * 50);
            if (currentTime - lastWaterAttackTime >= delay && CombatUtil.isIndicatorReady()) {
                conditionsMet = true;
            }
        }

        // Рандомизация кулдауна: ждем 1-3 тика после 87%
        if (conditionsMet) {
            if (clickDelayTimer == 0) {
                clickDelayTimer = System.currentTimeMillis() + (long)(Math.random() * 100); // 0-100мс
            } else if (currentTime >= clickDelayTimer) {
                shouldClick = true;
                KillAuraClicker.click(); // Зажимаем ЛКМ
                clickDelayTimer = 0;

                if (falling) critUsedThisJump = true;
                if (inWater) lastWaterAttackTime = currentTime;
            }
        } else {
            clickDelayTimer = 0;
        }
        
        wasMovingUp = movingUp;
    }
}
