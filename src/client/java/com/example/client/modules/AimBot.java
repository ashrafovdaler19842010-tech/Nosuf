package com.example.client.modules;

import com.example.client.FriendSyncManager;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Random;

public class AimBot {
    private static final Minecraft mc = Minecraft.getInstance();
    private static final Random random = new Random();

    // === НАСТРОЙКИ (меняются из GUI) ===
    public static boolean enabled = false;
    public static double range = 4.0;          // макс. дистанция (блоки)
    public static double fov = 90.0;           // угол обзора в градусах (360 = вся сфера)
    public static boolean onlySword = true;    // целиться только если в руке меч
    public static boolean onlyX = false;       // двигать только yaw, pitch оставить как есть
    public static boolean smooth = true;       // плавное наведение (speed/smooth)
    public static double speed = 0.35;         // сила наведения (0.05–1.0)
    public static double aimHeight = 0.85;     // 0.0 = ноги, 0.5 = грудь, 0.85 = шея
    public static boolean beforeHitbox = true; // целиться в точку ДО хитбокса (не внутри)
    public static boolean useInOut = true;     // включить ускорение/замедление
    public static double inBoost = 1.8;        // множитель скорости, если прицел далеко
    public static double outDamp = 0.55;       // множитель скорости, если почти навёлся

    // === ВНУТРЕННЕЕ ===
    private static Player target = null;
    private static long lastTargetTime = 0;
    private static final long TARGET_LOCK_MS = 400; // сколько держать цель, если прицел ушёл с неё

    public static void onTick() {
        if (!enabled) { target = null; return; }
        if (mc.player == null || mc.level == null) return;
        if (mc.gui.screen() != null) return;

        // 1. Фильтр по оружию
        if (onlySword && !mc.player.getMainHandItem().is(ItemTags.SWORDS)) {
            target = null;
            return;
        }

        // 2. Поддержание текущей цели (target lock)
        if (target != null && !isValidTarget(target)) {
            // цель вышла за range/fov или умерла — сбрасываем только если прошло TARGET_LOCK_MS
            if (System.currentTimeMillis() - lastTargetTime > TARGET_LOCK_MS) {
                target = null;
            } else {
                return; // ещё держим, но не наводимся (ждём возврата)
            }
        }

        // 3. Поиск новой цели, если нет текущей
        if (target == null) {
            target = findBestTarget();
            if (target == null) return;
            lastTargetTime = System.currentTimeMillis();
        } else {
            lastTargetTime = System.currentTimeMillis();
        }

        // 4. Расчёт точки прицеливания
        Vec3 aimPoint = getAimPoint(target);
        if (aimPoint == null) return;

        // 5. Наведение
        applyAim(aimPoint);
    }

    private static boolean isValidTarget(Player p) {
        if (p == null || !p.isAlive()) return false;
        if (p == mc.player) return false;
        if (FriendSyncManager.isFriend(p.getName().getString())) return false;

        double dist = mc.player.distanceTo(p);
        if (dist > range) return false;

        // FOV проверка (если fov < 360)
        if (fov < 360.0) {
            Vec3 look = mc.player.getLookAngle();
            Vec3 toTarget = p.position().add(0, p.getBbHeight() * 0.5, 0)
                    .subtract(mc.player.getEyePosition()).normalize();
            double dot = look.dot(toTarget);
            double angle = Math.toDegrees(Math.acos(Mth.clamp(dot, -1, 1)));
            if (angle > fov / 2.0) return false;
        }
        return true;
    }

    private static Player findBestTarget() {
        Player best = null;
        double bestAngle = Double.MAX_VALUE;
        Vec3 eye = mc.player.getEyePosition();
        Vec3 look = mc.player.getLookAngle();

        for (Player p : mc.level.players()) {
            if (p == mc.player || !p.isAlive()) continue;
            if (FriendSyncManager.isFriend(p.getName().getString())) continue;

            double dist = mc.player.distanceTo(p);
            if (dist > range) continue;

            Vec3 to = p.position().add(0, p.getBbHeight() * 0.5, 0).subtract(eye).normalize();
            double dot = look.dot(to);
            double angle = Math.toDegrees(Math.acos(Mth.clamp(dot, -1, 1)));
            if (fov < 360.0 && angle > fov / 2.0) continue;

            if (angle < bestAngle) {
                bestAngle = angle;
                best = p;
            }
        }
        return best;
    }

    private static Vec3 getAimPoint(Player p) {
        double h = p.getBbHeight();
        double yOffset = h * Mth.clamp(aimHeight, 0.0, 1.0);

        // Точка на "поверхности" хитбокса, обращённой к игроку, а не внутри
        Vec3 eye = mc.player.getEyePosition();
        Vec3 center = p.position().add(0, yOffset, 0);

        if (beforeHitbox) {
            // Сдвигаем точку к игроку на половину ширины хитбокса, чтобы не входить внутрь
            double halfWidth = p.getBbWidth() / 2.0;
            Vec3 dir = eye.subtract(center).normalize();
            return center.add(dir.scale(halfWidth + 0.05)); // чуть снаружи
        }
        return center;
    }

    private static void applyAim(Vec3 aimPoint) {
        Vec3 eye = mc.player.getEyePosition();
        Vec3 delta = aimPoint.subtract(eye);

        float targetYaw = (float) (Math.toDegrees(Math.atan2(delta.z, delta.x)) - 90.0);
        float targetPitch = (float) (-Math.toDegrees(Math.atan2(delta.y, Math.sqrt(delta.x * delta.x + delta.z * delta.z))));

        float currentYaw = mc.player.getYRot();
        float currentPitch = mc.player.getXRot();

        // Разница углов (нормализуем yaw)
        float yawDiff = Mth.wrapDegrees(targetYaw - currentYaw);
        float pitchDiff = Mth.wrapDegrees(targetPitch - currentPitch);

        // === IN/OUT множители ===
        double factor = 1.0;
        if (useInOut) {
            double angleDist = Math.sqrt(yawDiff * yawDiff + pitchDiff * pitchDiff);
            if (angleDist > 25.0) {
                factor = inBoost;   // далеко — ускоряем
            } else if (angleDist < 5.0) {
                factor = outDamp;   // почти навёлся — замедляем
            }
        }

        // === SMOOTH / SPEED ===
        float step = (float) (speed * factor);
        if (!smooth) {
            // Резкое наведение (speed = 1.0 значит мгновенно)
            currentYaw += yawDiff * step;
            currentPitch += pitchDiff * step;
        } else {
            // Плавное, с ограничением максимального шага за тик
            float maxStep = 12.0f; // градусов за тик
            float yawStep = Mth.clamp(yawDiff * step, -maxStep, maxStep);
            float pitchStep = Mth.clamp(pitchDiff * step, -maxStep, maxStep);
            currentYaw += yawStep;
            currentPitch += pitchStep;
        }

        // Только по X — не трогаем pitch
        if (onlyX) {
            mc.player.setYRot(currentYaw);
        } else {
            mc.player.setYRot(currentYaw);
            mc.player.setXRot(Mth.clamp(currentPitch, -90.0f, 90.0f));
        }
    }
}
