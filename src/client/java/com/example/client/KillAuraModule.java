package com.example.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.network.chat.Component;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class KillAuraModule {
    public static boolean enabled = false;
    public static float range = 4.2f;

    public static void tick() {
        if (!enabled) return;

        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null || client.screen != null) return;
        if (client.player.isDeadOrDying() || client.player.isSpectator()) return;

        // Ищем ближайшего врага
        List<Player> targets = client.level.players().stream()
                .filter(p -> p != client.player)
                .filter(LivingEntity::isAlive)
                .filter(p -> !FriendSyncManager.isFriend(p.getName().getString())) // Игнорируем друзей
                .filter(p -> client.player.distanceTo(p) <= range)
                .sorted(Comparator.comparingDouble(p -> client.player.distanceTo(p)))
                .collect(Collectors.toList());

        if (targets.isEmpty()) return;

        Player target = targets.get(0);

        // Крутим голову на цель (визуально и для сервера)
        rotateTo(target, client);

        // Проверяем кулдаун атаки (в 1.9+ версиях)
        if (client.player.getAttackStrengthScale(0.5f) >= 1.0f) {
            // Атакуем
            if (client.gameMode != null) {
                client.gameMode.attack(client.player, target);
                client.player.swing(InteractionHand.MAIN_HAND);
            }
        }
    }

    private static void rotateTo(LivingEntity target, Minecraft client) {
        double dx = target.getX() - client.player.getX();
        double dy = (target.getY() + target.getEyeHeight()) - (client.player.getY() + client.player.getEyeHeight());
        double dz = target.getZ() - client.player.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);

        float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0f;
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, dist));

        // Устанавливаем углы (можно плавно, но для килки обычно ставят резко)
        client.player.setYRot(yaw);
        client.player.setXRot(pitch);
    }
    
    public static void toggle() {
        enabled = !enabled;
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            client.player.sendSystemMessage(Component.literal("§aKillAura: " + (enabled ? "ON" : "OFF")));
        }
    }
}
