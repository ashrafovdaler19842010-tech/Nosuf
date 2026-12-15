package com.example.client.pvp;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.EntityHitResult;

public class TriggerBot {
    public static boolean enabled = false;

    private static long nextAttackTime = 0;
    private static boolean restoreSprint = false;
    private static long sprintRestoreAt = 0;

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        // Восстановление спринта (только после крита)
        if (restoreSprint && System.currentTimeMillis() >= sprintRestoreAt) {
            if (mc.options.keyUp != null) mc.options.keyUp.setDown(true);
            restoreSprint = false;
        }

        if (!enabled) return;
        if (System.currentTimeMillis() < nextAttackTime) return;

        Player target = getTarget(mc);
        if (target == null) return;
        if (FriendManager.isFriend(target.getName().getString())) return;

        boolean inWater = mc.player.isInWater() || mc.player.isInLava();
        boolean falling = !mc.player.onGround() && mc.player.fallDistance > 0 && !inWater;
        boolean grounded = mc.player.onGround();

        float attack = mc.player.getAttackStrengthScale(0.5f) * 100f;

        boolean canAttack = false;
        if (falling) {
            // Крит: только в падении, индикатор 89-93%
            if (attack >= 89f && attack <= 93f) canAttack = true;
        } else if (inWater) {
            // В воде без критов
            if (attack >= 89f) canAttack = true;
        } else if (grounded) {
            // На земле без критов
            if (attack >= 89f) canAttack = true;
        }

        if (!canAttack) return;

        // Сброс спринта ТОЛЬКО при крите (в падении)
        if (falling && mc.options.keyUp != null && mc.options.keyUp.isDown()) {
            mc.options.keyUp.setDown(false);
            restoreSprint = true;
            sprintRestoreAt = System.currentTimeMillis() + 1 + (int) (Math.random() * 3);
        }

        // ПРАВИЛЬНАЯ последовательность пакетов в 26.3:
        // 1) ServerboundAttackPacket (ID сущности)
        // 2) ServerboundPunchPacket (взмах)
        mc.player.connection.send(new ServerboundAttackPacket(target.getId()));
        mc.player.connection.send(ServerboundPunchPacket.INSTANCE);

        // Локальная анимация (пакет уже отправлен)
        mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);

        // Рандомизация 5 мс между ударами
        nextAttackTime = System.currentTimeMillis() + 5;
    }

    private static Player getTarget(Minecraft mc) {
        if (mc.hitResult instanceof EntityHitResult ehr) {
            Entity e = ehr.getEntity();
            if (e instanceof Player p && p.isAlive() && p != mc.player && mc.player.distanceTo(p) <= 3.0) {
                return p;
            }
        }
        return null;
    }
}
