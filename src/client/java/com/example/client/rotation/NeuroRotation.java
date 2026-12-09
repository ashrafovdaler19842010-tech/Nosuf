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

        float currentErrorYaw = Mth.wrapDegrees(idealYaw - mc.player.getYRot());
        float currentErrorPitch = Mth.wrapDegrees(idealPitch - mc.player.getXRot());

        // 1. БАЗОВЫЙ АИМ (очень быстрый, чтобы всегда попадать)
        float deltaYaw = currentErrorYaw * 0.65f;
        float deltaPitch = currentErrorPitch * 0.55f;

        // 2. ТВОИ ПАТТЕРНЫ (добавляют стиль, но не уводят от центра)
        if (activePattern == null || playIndex >= activePattern.steps.size()) {
            activePattern = AimRecorder.patterns.stream()
                    .filter(p -> Math.abs(p.startYawDiff - currentErrorYaw) < 25.0f)
                    .findFirst().orElse(null);
            if (activePattern != null) playIndex = 0;
        }

        if (activePattern != null && playIndex < activePattern.steps.size()) {
            float[] step = activePattern.steps.get(playIndex);
            // Ограничиваем паттерн микро-движением (до 0.3 градуса)
            deltaYaw += Mth.clamp(step[0], -0.3f, 0.3f);
            deltaPitch += Mth.clamp(step[1], -0.3f, 0.3f);
            playIndex++;
        }

        // 3. Микро-рандом
        deltaYaw += (float) ((Math.random() - 0.5) * 0.15f);
        deltaPitch += (float) ((Math.random() - 0.5) * 0.15f);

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
