package com.example.client.killaura;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;

import java.util.concurrent.ThreadLocalRandom;

public class TriggerBotManager {
    private static final Minecraft mc = Minecraft.getInstance();
    
    public static boolean useSprintReset = true;
    public static int sprintResetType = 0; // 0=Normal, 1=Legit
    public static boolean fallOneHit = false; 
    public static boolean onlyCrits = true;
    public static float attackRange = 3.0f;
    public static boolean freeLookSetting = true; // Настройка для GUI

    private static boolean hasHitThisFall = false;

    public static void update() {
        LivingEntity target = TargetManager.target;
        if (target == null) {
            hasHitThisFall = false;
            return;
        }

        // Строго 3 блока
        if (mc.player.distanceTo(target) > attackRange) return;
        
        // Кулдаун атаки
        if (mc.player.getAttackStrengthScale(1.5F) < 0.93F) return;

        // Только криты
        if (onlyCrits) {
            boolean canCrit = mc.player.fallDistance > 0 && !mc.player.onGround() && !mc.player.onClimbable() && !mc.player.isInWater();
            if (!canCrit) return;
        }

        // Fall One Hit
        if (fallOneHit) {
            if (!mc.player.onGround()) {
                if (hasHitThisFall) return; 
            } else {
                hasHitThisFall = false; 
            }
        }

        // Сброс спринта (Исправленный)
        if (useSprintReset && mc.player.isSprinting()) {
            boolean wasSprint = mc.options.keySprint.isDown();
            boolean wasForward = mc.options.keyUp.isDown();

            mc.player.setSprinting(false);
            mc.options.keySprint.setDown(false);
            mc.options.keyUp.setDown(false);

            try { Thread.sleep(ThreadLocalRandom.current().nextInt(5, 20)); } catch (InterruptedException ignored) {}

            if (wasSprint) {
                mc.player.setSprinting(true);
                mc.options.keySprint.setDown(true);
            }
            if (wasForward) mc.options.keyUp.setDown(true);
        }

        // РЕАЛЬНЫЙ КЛИК (Логика из Meteorist)
        mc.gameMode.attack(mc.player, target);
        mc.player.swing(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().getAttackAnimation(), false);

        if (fallOneHit && !mc.player.onGround()) {
            hasHitThisFall = true;
        }
    }
}
