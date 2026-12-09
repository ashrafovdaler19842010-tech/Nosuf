package com.example.client.modules;

import com.example.client.config.AuraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;

public class KillAuraBrain {
    // Флаги из твоего кода
    private static boolean attackedThisJump = false;
    private static double lastVelocityY = 0;
    private static boolean peakReached = false;
    private static int postPeakTicks = 0;
    
    // Настройки
    private static final int ATTACK_DELAY_TICKS = 2; // Задержка после пика прыжка
    private static final double REACH = 3.0;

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

        // 2. Получаем цель из прицела (строго то, на что ты смотришь)
        LivingEntity target = null;
        if (mc.hitResult instanceof EntityHitResult ehr) {
            Entity e = ehr.getEntity();
            if (e instanceof LivingEntity living) {
                target = living;
            }
        }

        if (target == null) return;
        
        // Игнорируем броню и себя
        if (target == mc.player || target instanceof ArmorStand) return;
        if (!target.isAlive()) return;

        // 3. Дистанция строго 3 блока
        double distanceSq = mc.player.distanceToSqr(target);
        if (distanceSq > REACH * REACH) return;

        // 4. Проверка кулдауна (строго 89-93%)
        float cooldown = mc.player.getAttackStrengthScale(0.5f);
        if (cooldown < 0.89f || cooldown > 0.93f) return;

        // 5. Проверка на крит (не на земле, не в воде, не на лестнице)
        boolean canCrit = !mc.player.onGround() && 
                          !mc.player.isInWater() && 
                          !mc.player.onClimbable();
        
        if (!canCrit) {
            lastVelocityY = 0;
            peakReached = false;
            postPeakTicks = 0;
            return;
        }

        // Если уже били за этот прыжок — молчим
        if (attackedThisJump) return;

        // 6. Логика пика прыжка (когда Y меняется с + на -)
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

        // Ждем 2 тика после пика (чтобы точно засчитался крит)
        if (!peakReached || postPeakTicks < ATTACK_DELAY_TICKS) return;

        // 7. УДАР (Имитация клика)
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
