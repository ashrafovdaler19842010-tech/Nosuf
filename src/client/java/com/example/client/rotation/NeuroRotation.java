package com.example.client.rotation;

import com.example.client.config.AuraConfig;
import com.example.client.modules.TargetManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class NeuroRotation {
    private static AimPattern activePattern = null;
    private static int playIndex = 0;

    // Скорости аим-ассиста (как в LiquidBounce / Doomsday)
    private static final float YAW_SPEED_1 = 0.25f; // Медленно (у цели)
    private static final float YAW_SPEED_2 = 0.65f; // Быстро (большой угол)
    private static final float PITCH_SPEED_1 = 0.20f;
    private static final float PITCH_SPEED_2 = 0.55f;

    private static final float ANGLE_THRESHOLD = 15.0f; // Граница переключения скоростей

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

        float currentErrorYaw = Mth.wrapDegrees(idealYaw - mc.player.getYRot());
        float currentErrorPitch = Mth.wrapDegrees(idealPitch - mc.player.getXRot());

        // --- 1. ПАТТЕРНЫ (твой стиль) ---
        if (activePattern == null || playIndex >= activePattern.steps.size()) {
            activePattern = AimRecorder.patterns.stream()
                    .filter(p -> Math.abs(p.startYawDiff - currentErrorYaw) < 30.0f)
                    .findFirst()
                    .orElse(null);
            if (activePattern != null) playIndex = 0;
        }

        // --- 2. АИМ-АССИСТ (математическая доводка) ---
        float assistYaw, assistPitch;

        // Speed 1 / Speed 2: если ошибка большая — быстрее, если маленькая — плавнее
        float absYaw = Math.abs(currentErrorYaw);
        float absPitch = Math.abs(currentErrorPitch);

        float speedYaw = (absYaw > ANGLE_THRESHOLD) ? YAW_SPEED_2 : YAW_SPEED_1;
        float speedPitch = (absPitch > ANGLE_THRESHOLD) ? PITCH_SPEED_2 : PITCH_SPEED_1;

        // Плавно интерполируем скорости для естественности
        speedYaw = Mth.lerp(Math.min(absYaw / 45.0f, 1.0f), YAW_SPEED_1, YAW_SPEED_2);
        speedPitch = Mth.lerp(Math.min(absPitch / 30.0f, 1.0f), PITCH_SPEED_1, PITCH_SPEED_2);

        assistYaw = currentErrorYaw * speedYaw;
        assistPitch = currentErrorPitch * speedPitch;

        // --- 3. СМЕШИВАНИЕ ---
        float finalDeltaYaw = assistYaw;
        float finalDeltaPitch = assistPitch;

        // Если есть паттерн — используем его дельту как "стиль", но подтягиваем ассистом
        if (activePattern != null && playIndex < activePattern.steps.size()) {
            float[] step = activePattern.steps.get(playIndex);
            // Паттерн даёт 60% стиля, ассист — 40% точности
            finalDeltaYaw = step[0] * 0.6f + assistYaw * 0.4f;
            finalDeltaPitch = step[1] * 0.6f + assistPitch * 0.4f;
            playIndex++;
        }

        // --- 4. ПРИМЕНЕНИЕ + GCD ---
        float newYaw = mc.player.getYRot() + finalDeltaYaw;
        float newPitch = mc.player.getXRot() + finalDeltaPitch;

        // GCD фикс (обязательно)
        newYaw = Math.round(newYaw / 0.15f) * 0.15f;
        newPitch = Math.round(newPitch / 0.15f) * 0.15f;

        mc.player.setYRot(newYaw);
        mc.player.setXRot(Mth.clamp(newPitch, -90.0f, 90.0f));
        mc.player.yBodyRot = newYaw;
        mc.player.yHeadRot = newYaw;
    }

    public static void reset() {
        activePattern = null;
        playIndex = 0;
    }
}
