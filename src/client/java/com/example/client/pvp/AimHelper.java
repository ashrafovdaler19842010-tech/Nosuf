package com.example.client.pvp;

import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

public class AimHelper {
    public static boolean enabled = false;
    public static int speedTicks = 0; // 0 — моментально (тот же тик), 1 — следующий тик
    public static double range = 3.0;

    // Оригинальные (не расширенные) хитбоксы, запоминаем при рендере
    private static final Map<Entity, AABB> originalBoxes = new HashMap<>();

    private static float savedYaw = 0f;
    private static float savedPitch = 0f;
    private static int restoreAtTick = -1;
    private static int currentTick = 0;
    private static Entity pendingTarget = null;
    private static float pendingYaw = 0f;
    private static float pendingPitch = 0f;

    public static void rememberOriginalBox(Entity entity, AABB box) {
        originalBoxes.put(entity, box);
    }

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
                attackLikeVanilla(mc, t);
            }
        }
    }

    /**
     * Вызывается из миксина при ЛКМ.
     * Возвращает true, если атака обработана нами (отменяем ваниль).
     */
    public static boolean onAttackRequested() {
        if (!enabled) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return false;

        Player target = findTarget(mc);
        if (target == null) return false;

        // Проверка: попал ли игрок в ОРИГИНАЛЬНЫЙ хитбокс
        if (isHittingOriginal(mc, target)) {
            // Если попал в оригинальный — аим не работает, пусть ваниль обрабатывает
            return false;
        }

        // Игрок промахивается по оригинальному, но цель в радиусе и в мнимом хитбоксе
        // Проверяем, что луч взгляда попадает в расширенный хитбокс (мнимый)
        if (!isHittingExpanded(mc, target)) {
            return false;
        }

        // Поворот к цели
        float[] rot = rotationsTo(mc, target);

        savedYaw = mc.player.getYRot();
        savedPitch = mc.player.getXRot();

        mc.player.setYRot(rot[0]);
        mc.player.setXRot(rot[1]);

        if (speedTicks == 0) {
            // Моментально в том же тике
            sendRotPacket(mc, rot[0], rot[1]);
            attackLikeVanilla(mc, target);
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

    private static void attackLikeVanilla(Minecraft mc, Entity target) {
        // Отправляем точно такие же пакеты, как ванилла при ЛКМ:
        // 1) пакет атаки через gameMode (он сам отправит interact)
        // 2) пакет взмаха руки (swing)
        mc.gameMode.attack(mc.player, target);
        mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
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
            if (d < bestDist) {
                bestDist = d;
                best = p;
            }
        }
        return best;
    }

    /** Проверка попадания луча взгляда в ОРИГИНАЛЬНЫЙ хитбокс цели */
    private static boolean isHittingOriginal(Minecraft mc, Player target) {
        AABB original = originalBoxes.get(target);
        if (original == null) original = target.getBoundingBox();
        return rayHitsBox(mc, original);
    }

    /** Проверка попадания луча взгляда в РАСШИРЕННЫЙ (мнимый) хитбокс */
    private static boolean isHittingExpanded(Minecraft mc, Player target) {
        AABB expanded = target.getBoundingBox(); // уже расширен миксином
        return rayHitsBox(mc, expanded);
    }

    private static boolean rayHitsBox(Minecraft mc, AABB box) {
        Vec3 start = mc.player.getEyePosition();
        Vec3 look = mc.player.getViewVector(1.0f);
        Vec3 end = start.add(look.multiply(range * 2)); // запас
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
