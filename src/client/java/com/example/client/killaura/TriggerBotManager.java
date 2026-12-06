package com.example.client.killaura;

import com.example.client.killaura.utils.ClickManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import java.util.concurrent.ThreadLocalRandom;

public class TriggerBotManager {
    private static final Minecraft mc = Minecraft.getInstance();
    
    public static boolean useSprintReset = true;
    public static boolean fallOneHit = false; 
    public static float attackRange = 3.0f;

    private static boolean hasHitThisFall = false;

    public static void update() {
        LivingEntity target = TargetManager.target;
        if (target == null) {
            hasHitThisFall = false;
            return;
        }

        // TriggerBot: бьем только если смотрим на цель
        if (mc.crosshairPickEntity != target) return;
        
        // Строго 3 блока
        if (mc.player.distanceTo(target) > attackRange) return;
        if (mc.player.getAttackStrengthScale(1.5F) < 0.93F) return;

        // Fall One Hit
        if (fallOneHit) {
            if (!mc.player.onGround()) {
                if (hasHitThisFall) return; 
            } else {
                hasHitThisFall = false; 
            }
        }

        // Sprint Reset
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

        // Реальный клик (с анимацией)
        ClickManager.performRealClick(target);

        if (fallOneHit && !mc.player.onGround()) {
            hasHitThisFall = true;
        }
    }
}
