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
    public static boolean swordOnly = true;
    public static int speedTicks = 2;      // 0..10
    public static double range = 3.0;
    public static double expandFactor = 1.4; // хитбокс ×1.4

    private static final Map<Entity, AABB> originalBoxes = new HashMap<>();

    private static int currentTick = 0;
    private static Entity pendingTarget = null;
    private static float pendingSavedYaw = 0f;
    private static float pendingSavedPitch = 0f;
    private static int restoreAtTick = -1;
    private static boolean freeLookActive = false;

    public static void rememberOriginalBox(Entity entity, AABB box) {
        originalBoxes.put(entity, box);
    }

    public static void tick() {
        currentTick++;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        if (restoreAtTick > 0 && currentTick >= restoreAtTick) {
            mc.player.setYRot(pendingSavedYaw);
            mc.player.setXRot(pendingSavedPitch);
            sendRotPacket(mc, pendingSavedYaw, pendingSavedPitch);

            if (freeLookActive) {
                KeyMapping.click(InputConstants.getKey("key.keyboard.v"));
                freeLookActive = false;
            }
            restoreAtTick = -1;
        }
    }

    public static boolean onAttackRequested() {
        if (!enabled) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return false;

        Player target = findTarget(mc);
        if (target == null) return false;

        if (swordOnly && !isHoldingSword(mc)) return false;

        target.getBoundingBox(); // чтобы миксин запомнил оригинал

        if (isHittingOriginal(mc, target)) return false;
        if (!isHittingExpanded(mc, target)) return false;

        float[] rot = rotationsToClosestPoint(mc, target);

        pendingSavedYaw = mc.player.getYRot();
        pendingSavedPitch = mc.player.getXRot();

        // FreeLook
        if (!freeLookActive) {
            KeyMapping.click(InputConstants.getKey("key.keyboard.v"));
            freeLookActive = true;
        }

        mc.player.setYRot(rot[0]);
        mc.player.setXRot(rot[1]);
        sendRotPacket(mc, rot[0], rot[1]);

        mc.gameMode.attack(mc.player, target);
        mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);

        if (speedTicks == 0) {
            mc.player.setYRot(pendingSavedYaw);
            mc.player.setXRot(pendingSavedPitch);
            sendRotPacket(mc, pendingSavedYaw, pendingSavedPitch);
            if (freeLookActive) {
                KeyMapping.click(InputConstants.getKey("key.keyboard.v"));
                freeLookActive = false;
            }
            restoreAtTick = -1;
        } else {
            restoreAtTick = currentTick + speedTicks;
        }

        return true;
    }

    private static boolean isHoldingSword(Minecraft mc) {
        var h = mc.player.getMainHandItem();
        return h.is(net.minecraft.world.item.Items.WOODEN_SWORD)
            || h.is(net.minecraft.world.item.Items.STONE_SWORD)
            || h.is(net.minecraft.world.item.Items.IRON_SWORD)
            || h.is(net.minecraft.world.item.Items.GOLDEN_SWORD)
            || h.is(net.minecraft.world.item.Items.DIAMOND_SWORD)
            || h.is(net.minecraft.world.item.Items.NETHERITE_SWORD);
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

    /**
     * Ближайшая точка AABB (clamp) к направлению взгляда.
     */
    private static float[] rotationsToClosestPoint(Minecraft mc, Entity target) {
        AABB box = originalBoxes.get(target);
        if (box == null) {
            target.getBoundingBox();
            box = originalBoxes.get(target);
        }
        if (box == null) box = target.getBoundingBox();

        Vec3 eye = mc.player.getEyePosition();
        Vec3 look = mc.player.getViewVector(1.0f);

        // Пересечение луча с AABB (ближайшая точка попадания), иначе — clamp к центру
        Vec3 hit = box.clip(eye, new Vec3(
            eye.x + look.x * range * 2,
            eye.y + look.y * range * 2,
            eye.z + look.z * range * 2
        )).orElse(null);

        // Если не попали — берём ближайшую точку AABB к направлению
        Vec3 point;
        if (hit != null) {
            point = hit;
        } else {
            double dx = target.getX() - eye.x;
            double dy = target.getEyeY() - eye.y;
            double dz = target.getZ() - eye.z;
            point = new Vec3(
                Math.clamp(eye.x + dx, box.minX, box.maxX),
                Math.clamp(eye.y + dy, box.minY, box.maxY),
                Math.clamp(eye.z + dz, box.minZ, box.maxZ)
            );
        }

        double dx = point.x - eye.x;
        double dy = point.y - eye.y;
        double dz = point.z - eye.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);

        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, horiz));
        return new float[]{yaw, pitch};
    }
}
