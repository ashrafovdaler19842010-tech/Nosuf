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
    private static float transitionFactor = 0.0f; 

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

        // 1. Ассист (по X работает всегда, по Y спасает от неба)
        float assistYaw = errorYaw * 0.5f; 
        float assistPitch = (Math.abs(errorPitch) > 30.0f) ? errorPitch * 0.5f : 0.0f;

        // 2. Паттерны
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
            patternYaw = step[0] * 1.5f; 
            patternPitch = step[1] * 1.5f;
            playIndex++;
            transitionFactor = Mth.lerp(0.1f, transitionFactor, 1.0f);
        } else {
            transitionFactor = Mth.lerp(0.15f, transitionFactor, 0.0f);
        }

        // 3. Смешивание
        float finalDeltaYaw = Mth.lerp(transitionFactor, assistYaw, patternYaw);
        float finalDeltaPitch = Mth.lerp(transitionFactor, assistPitch, patternPitch);

        if (Math.abs(errorYaw) < 2.0f && Math.abs(errorPitch) < 2.0f) {
            finalDeltaYaw += (float)((Math.random() - 0.5) * 0.2f);
            finalDeltaPitch += (float)((Math.random() - 0.5) * 0.2f);
        }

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
        transitionFactor = 0.0f;
    }
}
