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

        // Ищем паттерн
        if (activePattern == null || playIndex >= activePattern.steps.size()) {
            activePattern = AimRecorder.patterns.stream()
                    .filter(p -> Math.abs(p.startYawDiff - currentErrorYaw) < 25.0f)
                    .findFirst()
                    .orElse(null);
            if (activePattern != null) playIndex = 0;
        }

        float deltaYaw = 0;
        float deltaPitch = 0;

        if (activePattern != null && playIndex < activePattern.steps.size()) {
            // 1. Берем движение из ТВОЕГО паттерна (основная сила)
            float[] step = activePattern.steps.get(playIndex);
            deltaYaw = step[0];
            deltaPitch = step[1];

            // 2. Если паттерн не доводит до конца (промах), добавляем математическую коррекцию
            // Это гарантирует, что прицел остановится на игроке, а не пролетит мимо
            float correctionFactor = 0.25f;
            deltaYaw += currentErrorYaw * correctionFactor;
            deltaPitch += currentErrorPitch * correctionFactor;

            playIndex++;
        } else {
            // Если паттернов нет, работает чистый быстрый аим (Fallback)
            deltaYaw = currentErrorYaw * 0.5f;
            deltaPitch = currentErrorPitch * 0.5f;
        }

        // 3. Добавляем микро-тремор (обход FunTime)
        // Чтобы даже твой паттерн не был идеально ровным
        deltaYaw += (float) ((Math.random() - 0.5) * 0.4f);
        deltaPitch += (float) ((Math.random() - 0.5) * 0.4f);

        float newYaw = mc.player.getYRot() + deltaYaw;
        float newPitch = mc.player.getXRot() + deltaPitch;

        // GCD фикс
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
