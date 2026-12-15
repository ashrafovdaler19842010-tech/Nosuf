package com.example.client.pvp;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class AimAssist {
    public static boolean enabled = false;
    public static double speed1 = 5.0;
    public static double speed2 = 15.0;
    public static double range = 4.0;
    public static double angleThreshold = 15.0;

    private static double currentSpeed = 0;
    private static Player lockedTarget = null;

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null) return;

        if (!enabled) {
            lockedTarget = null;
            currentSpeed = 0;
            return;
        }

        // Проверка жизнеспособности текущей цели
        if (lockedTarget != null) {
            if (!lockedTarget.isAlive() || p.distanceTo(lockedTarget) > 5.0) {
                lockedTarget = null;
            }
        }

        // Поиск новой цели, если нет текущей
        if (lockedTarget == null) {
            lockedTarget = findTarget(mc, p);
        }

        if (lockedTarget == null) return;

        float targetYaw = getClosestYawX(mc, lockedTarget, p);
        float curYaw = p.getYRot();
        float delta = wrapDegrees(targetYaw - curYaw);

        double absDelta = Math.abs(delta);
        if (absDelta < 0.3) return;

        // Плавный переход между скоростями
        double targetSpeed = (absDelta < angleThreshold) ? speed1 : speed2;
        if (currentSpeed == 0) currentSpeed = targetSpeed;
        currentSpeed += (targetSpeed - currentSpeed) * 0.15;
        if (currentSpeed < 0.1) currentSpeed = 0.1;

        double step = Math.min(absDelta, currentSpeed);
        float newYaw = (float) (curYaw + Math.signum(delta) * step);

        p.setYRot(newYaw);
        p.connection.send(new ServerboundMovePlayerPacket.Rot(
                newYaw, p.getXRot(), p.onGround(), p.horizontalCollision
        ));
    }

    private static Player findTarget(Minecraft mc, LocalPlayer me) {
        Player best = null;
        double bestDist = range * range;
        for (Player p : mc.level.players()) {
            if (p == me || !p.isAlive() || FriendManager.isFriend(p.getName().getString())) continue;
            double d = me.distanceToSqr(p);
            if (d > bestDist) continue;
            float yawTo = getClosestYawX(mc, p, me);
            float diff = Math.abs(wrapDegrees(yawTo - me.getYRot()));
            if (diff > 45f) continue;
            bestDist = d;
            best = p;
        }
        return best;
    }

    private static float getClosestYawX(Minecraft mc, Player target, LocalPlayer me) {
        AABB box = target.getBoundingBox();
        Vec3 eye = me.getEyePosition();
        double cx = Math.clamp(eye.x, box.minX, box.maxX);
        double cz = Math.clamp(eye.z, box.minZ, box.maxZ);
        double dx = cx - eye.x;
        double dz = cz - eye.z;
        double horiz = Math.sqrt(dx * dx + dz * dz);
        if (horiz < 1e-6) return me.getYRot();
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    private static float wrapDegrees(float angle) {
        angle %= 360f;
        if (angle >= 180f) angle -= 360f;
        if (angle < -180f) angle += 360f;
        return angle;
    }
}
