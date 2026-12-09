package com.example.client.modules;

import com.example.client.config.AuraConfig;
import com.example.client.rotation.NeuroRotation;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.phys.Vec3;

public class KillAuraBrain {
    private static boolean attackedThisJump = false;
    private static double lastVelocityY = 0;
    private static boolean peakReached = false;
    private static int postPeakTicks = 0;
    
    private static final int ATTACK_DELAY_TICKS = 1; // 1 тик после пика
    private static final double REACH = 3.0; // Строго 3 блока

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !AuraConfig.enabled) return;

        // 1. Сброс при приземлении
        if (mc.player.onGround()) {
            attackedThisJump = false;
            lastVelocityY = 0;
            peakReached = false;
            postPeakTicks = 0;
        }

        // 2. Получаем цель
        TargetManager.updateTarget();
        LivingEntity target = TargetManager.getCurrentTarget();
        
        if (target == null || target == mc.player || target instanceof ArmorStand || !target.isAlive()) return;

        // 3. РОТАЦИЯ (наводит камеру)
        NeuroRotation.updateRotation();

        // 4. Дистанция строго 3 блока
        double distanceSq = mc.player.distanceToSqr(target);
        if (distanceSq > REACH * REACH) return;

        // 5. Проверка наведения (луч смотрит на игрока)
        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        Vec3 targetPos = TargetManager.getClosestHitboxPoint(target, eyePos);
        Vec3 lookVec = mc.player.getViewVector(1.0f);
        Vec3 toTarget = targetPos.subtract(eyePos).normalize();
        
        // Если прицел не на игроке (угол больше ~11 градусов), отмена
        if (lookVec.dot(toTarget) < 0.98) return;

        // 6. Кулдаун (строго от 89%)
        float cooldown = mc.player.getAttackStrengthScale(0.5f);
        if (cooldown < 0.89f) return; 

        // 7. Проверка на крит
        boolean canCrit = !mc.player.onGround() && 
                          !mc.player.isInWater() && 
                          !mc.player.onClimbable();
        
        if (!canCrit) {
            lastVelocityY = 0;
            peakReached = false;
            postPeakTicks = 0;
            return;
        }

        // Если уже били за этот прыжок — молчим (анти-спам)
        if (attackedThisJump) return;

        // 8. Логика пика прыжка (когда Y меняется с + на -)
        double currentVelY = mc.player.getDeltaMovement().y;
        boolean isPeak = lastVelocityY > 0 && currentVelY <= 0;

        if (isPeak) {
            peakReached = true;
            postPeakTicks = 0;
        }

        if (peakReached) {
            postPeakTicks++;
        }

        lastVelocityY = currentVelY;

        // Ждем 1 тик после пика (чтобы точно засчитался крит)
        if (!peakReached || postPeakTicks < ATTACK_DELAY_TICKS) return;

        // 9. УДАР (Имитация клика)
        if (mc.gameMode != null) {
            mc.gameMode.attack(mc.player, target);
            mc.player.swing(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().getAttackAnimation(), false);
        }

        // Блокируем повторный удар до приземления
        attackedThisJump = true;
        peakReached = false;
        postPeakTicks = 0;
    }
}
