package com.example.client.pvp;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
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
        }
    }

    public static boolean onAttackRequested() {
        if (!enabled) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return false;

        Player target = findTarget(mc);
        if (target == null) return false;

        // Попал в оригинальный хитбокс — аим не работает
        if (isHittingOriginal(mc, target)) return false;

        // Не попал даже в мнимый — аим не работает
        if (!isHittingExpanded(mc, target)) return false;

        float[] rot = rotationsTo(mc, target);

        if (speedTicks == 0) {
            // 0 тиков: локально крутим, шлём Rot, бьём, возвращаем локально
            float savedYaw = mc.player.getYRot();
            float savedPitch = mc.player.getXRot();

            mc.player.setYRot(rot[0]);
            mc.player.setXRot(rot[1]);
            sendRotPacket(mc, rot[0], rot[1]);
            attackLikeVanilla(mc, target);
            mc.player.setYRot(savedYaw);
            mc.player.setXRot(savedPitch);
        } else {
            // 1 тик: шлём Rot сейчас, удар в следующем тике
            sendRotPacket(mc, rot[0], rot[1]);
            pendingTarget = target;
        }

        return true; // отменяем ванильную атаку
    }

    private static void attackLikeVanilla(Minecraft mc, Entity target) {
        // Ванильная атака: gameMode.attack сам отправит Interact + нужную Swing-анимацию
        mc.gameMode.attack(mc.player, target);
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
        if (original == null) original = target.getBoundingBox();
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
