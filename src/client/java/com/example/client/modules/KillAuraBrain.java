package com.example.client.modules;

import com.example.client.config.AuraConfig;
import com.example.client.util.CombatUtil;
import com.example.client.rotation.RotationManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

public class KillAuraBrain {
    public static boolean shouldClick = false;
    
    private static boolean critUsedThisJump = false;
    private static boolean isKnockedBack = false;

    public static void tick() {
        shouldClick = false;
        Minecraft mc = Minecraft.getInstance();
        
        if (mc.player == null || !AuraConfig.enabled) return;
        if (!CombatUtil.isHoldingSword()) return;

        TargetManager.updateTarget();
        LivingEntity target = TargetManager.getCurrentTarget();
        
        // Проверка радиуса удара (3 блока)
        if (target == null || mc.player.distanceToSqr(target) > AuraConfig.attackRange * AuraConfig.attackRange) return;

        RotationManager.updateRotation();

        // УЛЬТРА-ПРОВЕРКА: Прицел должен физически смотреть на игрока, чтобы не бить в пустоту
        if (mc.crosshairPickEntity != target) return;

        boolean movingUp = CombatUtil.isMovingUp();
        boolean falling = CombatUtil.isFalling();
        boolean onGround = mc.player.onGround();
        boolean inWater = CombatUtil.isInWater();

        if (onGround) critUsedThisJump = false;

        // Защита от подлета от урона
        if (CombatUtil.isRecentlyHurt() && movingUp) isKnockedBack = true;
        if (falling || !movingUp) isKnockedBack = false;

        if (movingUp) return; // Ждем падения

        boolean canAttack = false;

        if (falling && !isKnockedBack && !inWater) {
            // КРИТ: Бьем моментально, если падаем и индикатор готов
            if (!critUsedThisJump && CombatUtil.isIndicatorReady()) {
                canAttack = true;
                critUsedThisJump = true;
            }
        } else if ((onGround || inWater) && !isKnockedBack) {
            // ЗЕМЛЯ/ВОДА: Бьем моментально по индикатору, без задержек
            if (CombatUtil.isIndicatorReady()) {
                canAttack = true;
            }
        }

        if (canAttack) shouldClick = true;
    }
}
