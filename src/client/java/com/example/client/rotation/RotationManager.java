package com.example.client.rotation;

import com.example.client.config.AuraConfig;
import com.example.client.modules.TargetManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class RotationManager {
    // --- Базовые скорости (градусы/тик) ---
    private static final float YAW_SPEED_MIN = 8.0f;   // За спиной (медленно)
    private static final float YAW_SPEED_MAX = 35.0f;  // Почти навелись (быстро)
    private static final float PITCH_SPEED_MIN = 6.0f; // В хитбоксе (медленно)
    private static final float PITCH_SPEED_MAX = 30.0f;// Вышли из хитбокса (быстро)

    // --- Порог "почти навелись" (градусы) ---
    private static final float YAW_CLOSE_THRESHOLD = 25.0f;
    private static final float PITCH_CLOSE_THRESHOLD = 12.0f;

    // --- GCD-фикс (шаг мыши) ---
    private static final float GCD = 0.15f;

    // --- Обход FunTime: тремор и паузы ---
    private static final float CONSTANT_ERROR = 0.18f;   // Постоянный микро-тремор
    private static final double SHORT_STOP_CHANCE = 0.015; // 1.5% шанс микро-паузы

    public static void updateRotation() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        LivingEntity target = TargetManager.getCurrentTarget();
        if (target == null || !AuraConfig.enabled) return;

        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        Vec3 targetPos = TargetManager.getClosestHitboxPoint(target, eyePos);

        double dx = targetPos.x - eyePos.x;
        double dy = targetPos.y - eyePos.y;
        double dz = targetPos.z - eyePos.z;
        double dist = Math.sqrt(dx * dx + dz * dz);

        float idealYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0F);
        float idealPitch = (float) (-Math.toDegrees(Math.atan2(dy, dist)));

        // --- 1. ВЫЧИСЛЕНИЕ РАЗНИЦЫ УГЛОВ ---
        float yawDiff = Mth.wrapDegrees(idealYaw - mc.player.getYRot());
        float pitchDiff = Mth.wrapDegrees(idealPitch - mc.player.getXRot());

        // --- 2. НЕЛИНЕЙНАЯ СКОРОСТЬ YAW ---
        float yawSpeed;
        if (Math.abs(yawDiff) > 90.0f) {
            // Цель за спиной: медленно
            yawSpeed = YAW_SPEED_MIN;
        } else if (Math.abs(yawDiff) > YAW_CLOSE_THRESHOLD) {
            // Цель сбоку: ускоряемся
            float t = 1.0f - (Math.abs(yawDiff) / 90.0f);
            yawSpeed = YAW_SPEED_MIN + (YAW_SPEED_MAX - YAW_SPEED_MIN) * t;
        } else {
            // Почти навелись: быстро
            yawSpeed = YAW_SPEED_MAX;
        }

        // --- 3. НЕЛИНЕЙНАЯ СКОРОСТЬ PITCH ---
        float pitchSpeed;
        if (Math.abs(pitchDiff) > PITCH_CLOSE_THRESHOLD) {
            // Вышли из хитбокса по Y: ускоряемся
            float t = Mth.clamp((Math.abs(pitchDiff) - PITCH_CLOSE_THRESHOLD) / 20.0f, 0.0f, 1.0f);
            pitchSpeed = PITCH_SPEED_MIN + (PITCH_SPEED_MAX - PITCH_SPEED_MIN) * t;
        } else {
            // Внутри хитбокса: плавно замедляемся
            float t = Math.abs(pitchDiff) / PITCH_CLOSE_THRESHOLD; 
            pitchSpeed = PITCH_SPEED_MIN * (0.5f + 0.5f * t);
        }

        // --- 4. ПРИМЕНЕНИЕ ШАГА С ОГРАНИЧЕНИЕМ ---
        float yawStep = Mth.clamp(yawDiff, -yawSpeed, yawSpeed);
        float pitchStep = Mth.clamp(pitchDiff, -pitchSpeed, pitchSpeed);

        // --- 5. ОБХОД FUNTIME: ТРЕМОР (ConstantError) ---
        float yawError = (float) ((Math.random() - 0.5) * 2.0 * CONSTANT_ERROR);
        float pitchError = (float) ((Math.random() - 0.5) * 2.0 * CONSTANT_ERROR);
        yawStep += yawError;
        pitchStep += pitchError;

        // --- 6. ОБХОД FUNTIME: SHORTSTOP (микро-пауза) ---
        if (Math.random() < SHORT_STOP_CHANCE) {
            return; // Имитация "замирания" мыши
        }

        // --- 7. ВЫЧИСЛЕНИЕ НОВЫХ УГЛОВ ---
        float newYaw = mc.player.getYRot() + yawStep;
        float newPitch = mc.player.getXRot() + pitchStep;

        // --- 8. GCD-ФИКС (обязательно для Polar) ---
        newYaw = Math.round(newYaw / GCD) * GCD;
        newPitch = Math.round(newPitch / GCD) * GCD;

        // --- 9. ПРИМЕНЕНИЕ ---
        mc.player.setYRot(newYaw);
        mc.player.setXRot(Mth.clamp(newPitch, -90.0f, 90.0f));
        mc.player.yBodyRot = newYaw;
        mc.player.yHeadRot = newYaw;
    }

    public static void reset() {}
}
