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
    public static int speedTicks = 5;       // 0..10
    public static double range = 3.0;
    public static double expandFactor = 1.4;

    private static final Map<Entity, AABB> originalBoxes = new HashMap<>();

    // Состояние последовательности
    private static int seqTick = -1;         // -1 = idle
    private static int aimTicks = 0;
    private static int holdTicks = 0;
    private static int returnTicks = 0;
    private static float startYaw = 0f, startPitch = 0f;
    private static float targetYaw = 0f, targetPitch = 0f;
    private static Entity seqTarget = null;
    private static boolean attacked = false;
    private static boolean freeLookActive = false;

    public static void rememberOriginalBox(Entity entity, AABB box) {
        originalBoxes.put(entity, box);
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (seqTick < 0) return;

        int total = aimTicks + holdTicks + returnTicks;
        if (seqTick >= total) {
            finishSequence(mc);
            return;
        }

        if (seqTick < aimTicks) {
            // Наведение: плавно от start к target
            float progress = (seqTick + 1) / (float) aimTicks;
            float yaw = lerpAngle(startYaw, targetYaw, progress);
            applyRot(mc, yaw, startPitch);
        } else if (seqTick == aimTicks) {
            // Первый тик hold — атака
            applyRot(mc, targetYaw, startPitch);
            if (!attacked) {
                attack(seqTarget);
                attacked = true;
            }
        } else if (seqTick < aimTicks + holdTicks) {
            // Держим на цели
            applyRot(mc, targetYaw, startPitch);
        } else {
            // Возврат: плавно от target к start
            int rTick = seqTick - (aimTicks + holdTicks);
            float progress = (rTick + 1) / (float) returnTicks;
            float yaw = lerpAngle(targetYaw, startYaw, progress);
            applyRot(mc, yaw, startPitch);
        }

        seqTick++;
        if (seqTick >= total) {
            finishSequence(mc);
        }
    }

    private static void finishSequence(Minecraft mc) {
        if (freeLookActive) {
            KeyMapping.click(InputConstants.getKey("key.keyboard.v"));
            freeLookActive = false;
        }
        seqTick = -1;
        attacked = false;
        seqTarget = null;
    }

    private static void applyRot(Minecraft mc, float yaw, float pitch) {
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
        sendRotPacket(mc, yaw, pitch);
    }

    public static boolean onAttackRequested() {
        if (!enabled) return false;
        if (seqTick >= 0) return true; // уже идёт, не мешаем

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return false;

        Player target = findTarget(mc);
        if (target == null) return false;

        if (swordOnly && !isHoldingSword(mc)) return false;

        target.getBoundingBox();

        if (isHittingOriginal(mc, target)) return false;
        if (!isHittingExpanded(mc, target)) return false;

        float[] rot = rotationsToClosestX(mc, target);

        startYaw = mc.player.getYRot();
        startPitch = mc.player.getXRot();
        targetYaw = rot[0];
        targetPitch = rot[1]; // = startPitch (не меняем)
        seqTarget = target;

        int N = Math.max(0, Math.min(10, speedTicks));

        if (N <= 1) {
            // Моментальный снап без FreeLook — всё в одном тике
            applyRot(mc, targetYaw, targetPitch);
            attack(target);
            applyRot(mc, startYaw, startPitch);
            seqTick = -1;
            attacked = false;
            return true;
        }

        aimTicks = (N - 1) / 2;
        holdTicks = 1;
        returnTicks = N - aimTicks - holdTicks;

        seqTick = 0;
        attacked = false;

        if (!freeLookActive) {
            KeyMapping.click(InputConstants.getKey("key.keyboard.v"));
            freeLookActive = true;
        }

        return true;
    }

    private static void attack(Entity target) {
        Minecraft mc = Minecraft.getInstance();
        if (target == null || !target.isAlive()) return;
        mc.gameMode.attack(mc.player, target);
        mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
    }

    private static float lerpAngle(float from, float to, float t) {
        float delta = wrapDegrees(to - from);
        return from + delta * t;
    }

    private static float wrapDegrees(float angle) {
        angle %= 360f;
        if (angle >= 180f) angle -= 360f;
        if (angle < -180f) angle += 360f;
        return angle;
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
     * Closest angle только по X (горизонтально).
     * Берём ближайшую точку AABB по X/Z к глазу игрока (clamp), yaw на неё.
     * Pitch не меняем.
     */
    private static float[] rotationsToClosestX(Minecraft mc, Entity target) {
        AABB box = originalBoxes.get(target);
        if (box == null) { target.getBoundingBox(); box = originalBoxes.get(target); }
        if (box == null) box = target.getBoundingBox();

        Vec3 eye = mc.player.getEyePosition();
        double cx = Math.clamp(eye.x, box.minX, box.maxX);
        double cz = Math.clamp(eye.z, box.minZ, box.maxZ);

        double dx = cx - eye.x;
        double dz = cz - eye.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);

        float yaw;
        if (horiz < 1e-6) {
            yaw = mc.player.getYRot();
        } else {
            yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        }
        return new float[]{yaw, mc.player.getXRot()};
    }
}
