package com.example.client.pvp;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public class AimHelper {
    public static boolean enabled = false;
    public static int speedTicks = 0;
    public static double range = 3.0;

    private static float savedYaw = 0f;
    private static float savedPitch = 0f;
    private static int restoreAtTick = -1;
    private static int currentTick = 0;
    private static Entity pendingTarget = null;
    private static float pendingYaw = 0f;
    private static float pendingPitch = 0f;

    public static void tick() {
        currentTick++;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        if (restoreAtTick > 0 && currentTick >= restoreAtTick) {
            mc.player.setYRot(savedYaw);
            mc.player.setXRot(savedPitch);
            restoreAtTick = -1;
        }

        if (pendingTarget != null) {
            Entity t = pendingTarget;
            pendingTarget = null;
            if (t.isAlive() && mc.player.distanceTo(t) <= range) {
                sendRotPacket(mc, pendingYaw, pendingPitch);
                mc.gameMode.attack(mc.player, t);
            }
        }
    }

    public static boolean onAttackRequested() {
        if (!enabled) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return false;

        Player target = findTarget(mc);
        if (target == null) return false;

        float[] rot = rotationsTo(mc, target);
        float yawDiff = Math.abs(wrapDegrees(rot[0] - mc.player.getYRot()));
        if (yawDiff > 90f) return false;

        if (wouldVanillaHit(mc, target)) return false;

        savedYaw = mc.player.getYRot();
        savedPitch = mc.player.getXRot();

        mc.player.setYRot(rot[0]);
        mc.player.setXRot(rot[1]);

        if (speedTicks == 0) {
            sendRotPacket(mc, rot[0], rot[1]);
            mc.gameMode.attack(mc.player, target);
            mc.player.setYRot(savedYaw);
            mc.player.setXRot(savedPitch);
            restoreAtTick = -1;
        } else {
            pendingTarget = target;
            pendingYaw = rot[0];
            pendingPitch = rot[1];
            restoreAtTick = currentTick + 2;
        }

        return true;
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

    private static boolean wouldVanillaHit(Minecraft mc, Player target) {
        HitResult hr = mc.hitResult;
        return hr instanceof EntityHitResult ehr && ehr.getEntity() == target;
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

    private static float wrapDegrees(float angle) {
        angle %= 360f;
        if (angle >= 180f) angle -= 360f;
        if (angle < -180f) angle += 360f;
        return angle;
    }
}
