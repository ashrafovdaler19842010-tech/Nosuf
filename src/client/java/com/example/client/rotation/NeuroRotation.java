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

        // Текущая ошибка (насколько Думик еще не довел)
        float errorYaw = Mth.wrapDegrees(idealYaw - mc.player.getYRot());
        float errorPitch = Mth.wrapDegrees(idealPitch - mc.player.getXRot());

        // Ищем паттерн
        if (activePattern == null || playIndex >= activePattern.steps.size()) {
            activePattern = AimRecorder.patterns.stream()
                    .filter(p -> Math.abs(p.startYawDiff - errorYaw) < 20.0f)
                    .findFirst().orElse(null);
            if (activePattern != null) playIndex = 0;
        }

        float deltaYaw = 0.0f;
        float deltaPitch = 0.0f;

        if (activePattern != null && playIndex < activePattern.steps.size()) {
            // Вычисляем дельту паттерна (разницу между шагами)
            float lastErrY = (playIndex > 0) ? activePattern.steps.get(playIndex - 1)[0] : activePattern.startYawDiff;
            float currErrY = activePattern.steps.get(playIndex)[0];
            float lastErrP = (playIndex > 0) ? activePattern.steps.get(playIndex - 1)[1] : activePattern.startPitchDiff;
            float currErrP = activePattern.steps.get(playIndex)[1];

            // Применяем дельту (ускоряем в 1.5 раза)
            deltaYaw = (currErrY - lastErrY) * 1.5f;
            deltaPitch = (currErrP - lastErrP) * 1.5f;
            
            playIndex++;
        } else {
            // Если паттернов нет, просто чуть-чуть помогаем Думику (10% от ошибки)
            deltaYaw = errorYaw * 0.1f;
            deltaPitch = errorPitch * 0.1f;
        }

        // Применяем дельту к текущим углам (которые выставил Думик)
        float newYaw = mc.player.getYRot() + deltaYaw;
        float newPitch = mc.player.getXRot() + deltaPitch;

        // GCD-фикс
        newYaw = Math.round(newYaw / 0.15f) * 0.15f;
        newPitch = Math.round(newPitch / 0.15f) * 0.15f;

        // Применяем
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
