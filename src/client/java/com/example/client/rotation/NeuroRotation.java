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

        float idealYaw = (float) (Math.toDegrees(Math.atan2(targetPos.z - eyePos.z, targetPos.x - eyePos.x)) - 90.0F);
        float idealPitch = (float) (-Math.toDegrees(Math.atan2(targetPos.y - eyePos.y, Math.sqrt(Math.pow(targetPos.x - eyePos.x, 2) + Math.pow(targetPos.z - eyePos.z, 2)))));

        // Текущая ошибка (насколько мы далеки от идеала)
        float currentErrorYaw = Mth.wrapDegrees(idealYaw - mc.player.getYRot());
        float currentErrorPitch = Mth.wrapDegrees(idealPitch - mc.player.getXRot());

        // Ищем паттерн, который начинался с похожего угла
        if (activePattern == null || playIndex >= activePattern.steps.size()) {
            activePattern = AimRecorder.patterns.stream()
                    .filter(p -> Math.abs(p.startYawDiff - currentErrorYaw) < 30.0f)
                    .filter(p -> Math.abs(p.startPitchDiff - currentErrorPitch) < 30.0f)
                    .findFirst()
                    .orElse(null);

            if (activePattern != null) {
                playIndex = 0;
            }
        }

        if (activePattern != null && playIndex < activePattern.steps.size()) {
            float[] stepError = activePattern.steps.get(playIndex);
            
            // Вычисляем прогресс: насколько ты сократил ошибку на этом шаге
            float progressY = stepError[0] / activePattern.startYawDiff;
            float progressP = (Math.abs(activePattern.startPitchDiff) > 0.1f) ? stepError[1] / activePattern.startPitchDiff : progressY;
            
            // Применяем этот прогресс к текущей ошибке
            float newErrorYaw = currentErrorYaw * progressY;
            float newErrorPitch = currentErrorPitch * progressP;
            
            // Новая позиция = идеал - остаток ошибки
            float newYaw = idealYaw - newErrorYaw;
            float newPitch = idealPitch - newErrorPitch;

            newYaw = Math.round(newYaw / 0.15f) * 0.15f;
            newPitch = Math.round(newPitch / 0.15f) * 0.15f;

            mc.player.setYRot(newYaw);
            mc.player.setXRot(Mth.clamp(newPitch, -90.0f, 90.0f));
            mc.player.yBodyRot = newYaw;
            mc.player.yHeadRot = newYaw;

            playIndex++;
        } else {
            // Если паттернов нет — базовый аим
            float newYaw = mc.player.getYRot() + (currentErrorYaw * 0.4f);
            float newPitch = mc.player.getXRot() + (currentErrorPitch * 0.4f);
            
            newYaw = Math.round(newYaw / 0.15f) * 0.15f;
            newPitch = Math.round(newPitch / 0.15f) * 0.15f;

            mc.player.setYRot(newYaw);
            mc.player.setXRot(Mth.clamp(newPitch, -90.0f, 90.0f));
            mc.player.yBodyRot = newYaw;
            mc.player.yHeadRot = newYaw;
        }
    }

    public static void reset() {
        activePattern = null;
        playIndex = 0;
    }
}
