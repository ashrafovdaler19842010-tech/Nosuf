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

    // Скорости аим-ассиста (как в Doomsday)
    private static final float YAW_SPEED_1 = 0.35f; // Плавно у цели
    private static final float YAW_SPEED_2 = 0.75f; // Быстро при большом угле
    private static final float PITCH_SPEED_1 = 0.30f;
    private static final float PITCH_SPEED_2 = 0.65f;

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

        // --- 1. АИМ-АССИСТ (основная наводка) ---
        float absYaw = Math.abs(currentErrorYaw);
        float absPitch = Math.abs(currentErrorPitch);

        // Плавная интерполяция скорости (Speed 1 -> Speed 2)
        float speedYaw = Mth.lerp(Math.min(absYaw / 30.0f, 1.0f), YAW_SPEED_1, YAW_SPEED_2);
        float speedPitch = Mth.lerp(Math.min(absPitch / 20.0f, 1.0f), PITCH_SPEED_1, PITCH_SPEED_2);

        float assistYaw = currentErrorYaw * speedYaw;
        float assistPitch = currentErrorPitch * speedPitch;

        // --- 2. ПАТТЕРН (только микро-шум для человечности) ---
        if (activePattern == null || playIndex >= activePattern.steps.size()) {
            activePattern = AimRecorder.patterns.stream()
                    .filter(p -> Math.abs(p.startYawDiff - currentErrorYaw) < 30.0f)
                    .findFirst()
                    .orElse(null);
            if (activePattern != null) playIndex = 0;
        }

        float finalDeltaYaw = assistYaw;
        float finalDeltaPitch = assistPitch;

        if (activePattern != null && playIndex < activePattern.steps.size()) {
            float[] step = activePattern.steps.get(playIndex);
            // Берем записанную дельту, но ограничиваем ее до 1 градуса (шум)
            float noiseYaw = Mth.clamp(step[0], -1.0f, 1.0f);
            float noisePitch = Mth.clamp(step[1], -1.0f, 1.0f);
            
            finalDeltaYaw += noiseYaw * 0.5f;
            finalDeltaPitch += noisePitch * 0.5f;
            playIndex++;
        }

        // --- 3. ПРИМЕНЕНИЕ + GCD ---
        float newYaw = mc.player.getYRot() + finalDeltaYaw;
        float newPitch = mc.player.getXRot() + finalDeltaPitch;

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
