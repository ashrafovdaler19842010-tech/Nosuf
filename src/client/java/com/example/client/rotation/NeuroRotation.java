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

        float errorYaw = Mth.wrapDegrees(idealYaw - mc.player.getYRot());
        float errorPitch = Mth.wrapDegrees(idealPitch - mc.player.getXRot());

        // --- 1. БАЗОВЫЙ АИМ (Doomsday) - 80% ---
        // Увеличенные скорости (быстро издалека, плавно вблизи)
        float yawSpeed = (Math.abs(errorYaw) > 20.0f) ? 0.9f : 0.45f;
        float pitchSpeed = (Math.abs(errorPitch) > 15.0f) ? 0.75f : 0.35f;
        
        float assistYaw = errorYaw * yawSpeed;
        float assistPitch = errorPitch * pitchSpeed;

        // --- 2. ПАТТЕРНЫ - 20% ---
        if (activePattern == null || playIndex >= activePattern.steps.size()) {
            activePattern = AimRecorder.patterns.stream()
                    .filter(p -> Math.abs(p.startYawDiff - errorYaw) < 20.0f)
                    .findFirst().orElse(null);
            if (activePattern != null) playIndex = 0;
        }

        float patternYaw = 0.0f;
        float patternPitch = 0.0f;

        if (activePattern != null && playIndex < activePattern.steps.size()) {
            float[] step = activePattern.steps.get(playIndex);
            // Берем паттерн, но не даем ему делать резких скачков
            patternYaw = Mth.clamp(step[0], -2.0f, 2.0f);
            patternPitch = Mth.clamp(step[1], -2.0f, 2.0f);
            playIndex++;
        }

        // Смешиваем: 80% Аим + 20% Паттерн
        float finalYaw = mc.player.getYRot() + (assistYaw * 0.8f) + (patternYaw * 0.2f);
        float finalPitch = mc.player.getXRot() + (assistPitch * 0.8f) + (patternPitch * 0.2f);

        // GCD-фикс
        finalYaw = Math.round(finalYaw / 0.15f) * 0.15f;
        finalPitch = Math.round(finalPitch / 0.15f) * 0.15f;

        mc.player.setYRot(finalYaw);
        mc.player.setXRot(Mth.clamp(finalPitch, -90.0f, 90.0f));
        mc.player.yBodyRot = finalYaw;
        mc.player.yHeadRot = finalYaw;
    }

    public static void reset() {
        activePattern = null;
        playIndex = 0;
    }
}
