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

        float currentErrorYaw = Mth.wrapDegrees(idealYaw - mc.player.getYRot());
        float currentErrorPitch = Mth.wrapDegrees(idealPitch - mc.player.getXRot());

        // Ищем паттерн, если его нет или он закончился
        if (activePattern == null || playIndex >= activePattern.steps.size()) {
            activePattern = AimRecorder.patterns.stream()
                    .filter(p -> Math.abs(p.startYawDiff - currentErrorYaw) < 30.0f)
                    .findFirst()
                    .orElse(null);

            if (activePattern != null) playIndex = 0;
        }

        if (activePattern != null && playIndex < activePattern.steps.size()) {
            float[] step = activePattern.steps.get(playIndex);
            float deltaYaw = step[0];
            float deltaPitch = step[1];
            
            // Применяем дельту, но мягко корректируем, если ошибка слишком большая
            // (чтобы не улететь, если цель резко сместилась)
            float correctionYaw = (Math.abs(currentErrorYaw) > 10.0f) ? currentErrorYaw * 0.1f : 0;
            float correctionPitch = (Math.abs(currentErrorPitch) > 10.0f) ? currentErrorPitch * 0.1f : 0;
            
            float newYaw = mc.player.getYRot() + deltaYaw + correctionYaw;
            float newPitch = mc.player.getXRot() + deltaPitch + correctionPitch;

            newYaw = Math.round(newYaw / 0.15f) * 0.15f;
            newPitch = Math.round(newPitch / 0.15f) * 0.15f;

            mc.player.setYRot(newYaw);
            mc.player.setXRot(Mth.clamp(newPitch, -90.0f, 90.0f));
            mc.player.yBodyRot = newYaw;
            mc.player.yHeadRot = newYaw;

            playIndex++;
        } else {
            // Fallback: быстрый аим, если паттернов нет
            float newYaw = mc.player.getYRot() + (currentErrorYaw * 0.5f);
            float newPitch = mc.player.getXRot() + (currentErrorPitch * 0.5f);
            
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
