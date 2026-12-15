package com.example.client.pvp;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public class AimHelper {
    public static boolean enabled = false;
    public static int speedTicks = 0; // 0 = тот же тик, 1 = следующий
    public static double range = 3.0;

    private static final Map<Entity, AABB> originalBoxes = new HashMap<>();

    private static int currentTick = 0;
    private static Entity pendingTarget = null;
    private static float pendingSavedYaw = 0f;
    private static float pendingSavedPitch = 0f;

    public static void rememberOriginalBox(Entity entity, AABB box) {
        originalBoxes.put(entity, box);
    }

    public static void tick() {
        currentTick++;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        if (pendingTarget != null) {
            Entity t = pendingTarget;
            pendingTarget = null;
            if (t.isAlive() && mc.player.distanceTo(t) <= range) {
                attackLikeVanilla(mc, t);
            }
            // Возврат углов и обратный Rot
            mc.player.setYRot(pendingSavedYaw);
            mc.player.setXRot(pendingSavedPitch);
            sendRotPacket(mc, pendingSavedYaw, pendingSavedPitch);
            // Возврат FreeLook (повторное нажатие V)
            KeyMapping.click(InputConstants.getKey("key.keyboard.v"));
        }
    }

    public static boolean onAttackRequested() {
        if (!enabled) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return false;

        Player target = findTarget(mc);
        if (target == null) return false;

        // Убедиться, что оригинальный хитбокс сохранён миксином
        target.getBoundingBox();

        // Если попал в оригинальный — ванилла, аим не трогаем
        if (isHittingOriginal(mc, target)) return false;
        // Если не попал даже в мнимый — аим не трогаем
        if (!isHittingExpanded(mc, target)) return false;

        float[] rot = rotationsTo(mc, target);

        if (speedTicks == 0) {
            float savedYaw = mc.player.getYRot();
            float savedPitch = mc.player.getXRot();

            // Включаем FreeLook (нажатие V)
            KeyMapping.click(InputConstants.getKey("key.keyboard.v"));

            mc.player.setYRot(rot[0]);
            mc.player.setXRot(rot[1]);
            sendRotPacket(mc, rot[0], rot[1]);

            attackLikeVanilla(mc, target);

            mc.player.setYRot(savedYaw);
            mc.player.setXRot(savedPitch);
            sendRotPacket(mc, savedYaw, savedPitch);

            // Выключаем FreeLook (повторное нажатие V)
            KeyMapping.click(InputConstants.getKey("key.keyboard.v"));
        } else {
            pendingSavedYaw = mc.player.getYRot();
            pendingSavedPitch = mc.player.getXRot();

            // Включаем FreeLook
            KeyMapping.click(InputConstants.getKey("key.keyboard.v"));

            mc.player.setYRot(rot[0]);
            mc.player.setXRot(rot[1]);
            sendRotPacket(mc, rot[0], rot[1]);

            pendingTarget = target;
        }

        return true;
    }

    private static void attackLikeVanilla(Minecraft mc, Entity target) {
        // 1) Пакет атаки
        mc.gameMode.attack(mc.player, target);
        // 2) Пакет взмаха (PunchPacket) — ровно как при ванильном ЛКМ
        mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
    }

    private static void sendRotPacket(Minecraft mc, float yaw, float pitch) {
        if (mc.player == null || mc.player.connection == null) return;
        mc.player.connection.send(
            new ServerboundMovePlayerPacket.Rot(
                yaw, pitch, mc.player.onGround(), mc.player.horizontalCollision
            )
        );
    }

    private static Player findTarget(Minecraft mc) {
        Player best = null;
        double bestDist = range * range;
        for (Player p : mc.level.players()) {
            if (p == mc.player || !p.isAlive()) continue;
            double d = mc.player.distanceToSqr(p);
            if (d < bestDist) { bestDist = d; best = p; }
        }
        return best;
    }

    private static boolean isHittingOriginal(Minecraft mc, Player target) {
        AABB original = originalBoxes.get(target);
        if (original == null) {
            target.getBoundingBox();
            original = originalBoxes.get(target);
        }
        if (original == null) return false;
        return rayHitsBox(mc, original);
    }

    private static boolean isHittingExpanded(Minecraft mc, Player target) {
        AABB expanded = target.getBoundingBox();
        return rayHitsBox(mc, expanded);
    }

    private static boolean rayHitsBox(Minecraft mc, AABB box) {
        Vec3 start = mc.player.getEyePosition();
        Vec3 look = mc.player.getViewVector(1.0f);
        double dist = range * 2.0;
        Vec3 end = new Vec3(
            start.x + look.x * dist,
            start.y + look.y * dist,
            start.z + look.z * dist
        );
        return box.clip(start, end).isPresent();
    }

    private static float[] rotationsTo(Minecraft mc, Entity target) {
        double dx = target.getX() - mc.player.getX();
        double dy = target.getEyeY() - mc.player.getEyeY();
        double dz = target.getZ() - mc.player.getZ();
        double horiz = Math.sqrt(dx * dx + dz * dz);

        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, horiz));
        return new float[]{yaw, pitch};
    }
}
