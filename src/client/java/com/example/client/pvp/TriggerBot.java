package com.example.client.pvp;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.EntityHitResult;

public class TriggerBot {
    public static boolean enabled = false;

    private static boolean restoreSprint = false;
    private static long sprintRestoreAt = 0;
    private static long groundTimer = 0;
    private static boolean wasFalling = false;
    private static boolean inWaterLast = false;

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        // Восстановление спринта (через 1-3 мс после сброса)
        if (restoreSprint && System.currentTimeMillis() >= sprintRestoreAt) {
            if (mc.options.keyUp != null) mc.options.keyUp.setDown(true);
            restoreSprint = false;
        }

        if (!enabled) return;

        Player target = getTarget(mc);
        if (target == null) return;
        if (FriendManager.isFriend(target.getName().getString())) return;

        boolean inWater = mc.player.isInWater() || mc.player.isInLava();
        boolean falling = !mc.player.onGround() && mc.player.fallDistance > 0 && !inWater;
        boolean grounded = mc.player.onGround();

        long now = System.currentTimeMillis();
        float attack = mc.player.getAttackStrengthScale(0.5f) * 100f;

        // Обновление таймера 0.8с
        if (grounded && wasFalling) {
            groundTimer = now + 800;
        }
        wasFalling = falling;

        boolean shouldAttack = false;

        if (falling) {
            // Крит-условие
            if (attack >= 89f && attack <= 93f) shouldAttack = true;
        } else if (inWater) {
            // Вода/лава — без критов
            if (attack >= 89f) shouldAttack = true;
        } else if (grounded) {
            // На земле: если только что приземлился — ждём 0.8с
            if (now >= groundTimer) {
                if (attack >= 89f) shouldAttack = true;
            }
        }

        if (shouldAttack) {
            // Сброс спринта на 1-3 мс
            if (mc.options.keyUp != null && mc.options.keyUp.isDown()) {
                mc.options.keyUp.setDown(false);
                restoreSprint = true;
                sprintRestoreAt = now + (1 + (int) (Math.random() * 3)); // 1-3 мс
            }

            mc.gameMode.attack(mc.player, target);
            mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        }
    }

    private static Player getTarget(Minecraft mc) {
        if (mc.hitResult instanceof EntityHitResult ehr) {
            var e = ehr.getEntity();
            if (e instanceof Player p && p.isAlive() && p != mc.player && mc.player.distanceTo(p) <= 3.0) {
                return p;
            }
        }
        return null;
    }
}
