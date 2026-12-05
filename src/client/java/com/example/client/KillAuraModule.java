package com.example.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.tags.ItemTags;
import net.minecraft.network.chat.Component;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class KillAuraModule {
    public static boolean enabled = false;
    public static float range = 4.2f;

    // Настройки, которые меняются в GUI
    public static int rotationMode = 0; // 0 = Normal (плавно), 1 = Snap (резко)
    public static boolean onlyCriticals = false;
    public static boolean onlySword = false;

    public static void tick() {
        if (!enabled) return;

        Minecraft client = Minecraft.getInstance();
        // В 26.3 проверяем открытый экран через client.gui.screen()
        if (client.player == null || client.level == null || client.gui.screen() != null) return;
        if (client.player.isDeadOrDying() || client.player.isSpectator()) return;

        // Проверка на меч (в 26.3 используется ItemTags.SWORDS)
        if (onlySword && !client.player.getMainHandItem().is(ItemTags.SWORDS)) {
            return;
        }

        // Проверка на криты (только если падаем)
        if (onlyCriticals) {
            boolean canCrit = client.player.fallDistance > 0.0F && !client.player.onGround() 
                    && !client.player.onClimbable() && !client.player.isInWater() 
                    && !client.player.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS) 
                    && client.player.getVehicle() == null;
            if (!canCrit) return;
        }

        // Ищем ближайшего врага (игнорируя друзей)
        List<Player> targets = client.level.players().stream()
                .filter(p -> p != client.player)
                .filter(LivingEntity::isAlive)
                .filter(p -> !FriendSyncManager.isFriend(p.getName().getString()))
                .filter(p -> client.player.distanceTo(p) <= range)
                .sorted(Comparator.comparingDouble(p -> client.player.distanceTo(p)))
                .collect(Collectors.toList());

        if (targets.isEmpty()) return;

        Player target = targets.get(0);

        // Повороты
        if (rotationMode == 0) {
            rotateToSmooth(target, client);
        } else {
            rotateToSnap(target, client);
        }

        // Атака с учетом кулдауна
        if (client.player.getAttackStrengthScale(0.5f) >= 1.0f) {
            if (client.gameMode != null) {
                client.gameMode.attack(client.player, target);
                // В 26.3 swing требует 3 аргумента
                client.player.swing(InteractionHand.MAIN_HAND, net.minecraft.world.entity.player.Player.SwingAnimation.WHACK, true);
            }
        }
    }

    private static void rotateToSnap(LivingEntity target, Minecraft client) {
        double dx = target.getX() - client.player.getX();
        double dy = (target.getY() + target.getEyeHeight()) - (client.player.getY() + client.player.getEyeHeight());
        double dz = target.getZ() - client.player.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0f;
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, dist));
        client.player.setYRot(yaw);
        client.player.setXRot(pitch);
    }

    private static void rotateToSmooth(LivingEntity target, Minecraft client) {
        double dx = target.getX() - client.player.getX();
        double dy = (target.getY() + target.getEyeHeight()) - (client.player.getY() + client.player.getEyeHeight());
        double dz = target.getZ() - client.player.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        float targetYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0f;
        float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, dist));
        float yawDiff = net.minecraft.util.Mth.wrapDegrees(targetYaw - client.player.getYRot());
        float pitchDiff = net.minecraft.util.Mth.wrapDegrees(targetPitch - client.player.getXRot());
        float speed = 35.0f;
        client.player.setYRot(client.player.getYRot() + Math.min(Math.abs(yawDiff), speed) * Math.signum(yawDiff));
        client.player.setXRot(client.player.getXRot() + Math.min(Math.abs(pitchDiff), speed) * Math.signum(pitchDiff));
    }
}
