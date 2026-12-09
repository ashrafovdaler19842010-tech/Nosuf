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

    // Скорости из Doomsday
    private static final float YAW_SPEED_1 = 0.35f; // У цели
    private static final float YAW_SPEED_2 = 0.85f; // Далеко
    private static final float PITCH_SPEED_1 = 0.25f;
    private static final float PITCH_SPEED_2 = 0.65f;

    public static void updateRotation() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        LivingEntity target = TargetManager.getCurrentTarget();
        if (target == null || !AuraConfig.enabled) return;

        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        Vec3 targetPos = TargetManager.getClosestHitboxPoint(target, eyePos);

        float idealYaw = (float) (Math.toDegrees(Math.atan2(targetPos.z - eyePos.z, targetPos.x - eyePos.x)) - 90.0F);
        float idealPitch = (float) (-Math.toDegrees(Math.atan2(targetPos.y - eyePos.y, Math.sqrt(Math.pow(targetPos.x - eyePos.x, 2) + Math.pow(targetPos.z - eyePos.z, 2)))));

        float currentErrorYaw = Mth.wrapDegrees(idealYaw - mc.player.getYRot());
        float currentErrorPitch = Mth.wrapDegrees(idealPitch - mc.player.getXRot());

        // 1. Базовый аим (математика)
        float deltaYaw = 0, deltaPitch = 0;
        float absYaw = Math.abs(currentErrorYaw);
        float absPitch = Math.abs(currentErrorPitch);
        
        float speedYaw = Mth.lerp(Math.min(absYaw / 30.0f, 1.0f), YAW_SPEED_1, YAW_SPEED_2);
        float speedPitch = Mth.lerp(Math.min(absPitch / 15.0f, 1.0f), PITCH_SPEED_1, PITCH_SPEED_2);
        
        deltaYaw += currentErrorYaw * speedYaw;
        deltaPitch += currentErrorPitch * speedPitch;

        // 2. Паттерны (нейро)
        if (activePattern == null || playIndex >= activePattern.steps.size()) {
            // Рандомизация: иногда берем не самый похожий, чтобы не палиться
            activePattern = AimRecorder.patterns.stream()
                    .filter(p -> Math.abs(p.startYawDiff - currentErrorYaw) < 40.0f)
                    .findFirst().orElse(null);
            if (activePattern != null) playIndex = 0;
        }

        if (activePattern != null && playIndex < activePattern.steps.size()) {
            float[] step = activePattern.steps.get(playIndex);
            // Ускоряем паттерн в 1.5 раза
            deltaYaw += step[0] * 1.5f;
            // Паттерн не трогает Pitch, чтобы не улететь
            playIndex++;
        }

        float newYaw = mc.player.getYRot() + deltaYaw;
        float newPitch = mc.player.getXRot() + deltaPitch;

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
