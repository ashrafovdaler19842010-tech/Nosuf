package com.example.client.rotation;

import com.example.client.config.AuraConfig;
import com.example.client.modules.TargetManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class AimRotation {
    public static void updateRotation() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        TargetManager.updateTarget();
        LivingEntity target = TargetManager.getCurrentTarget();
        
        if (target == null || !AuraConfig.enabled) return;

        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        // Ищем ближайший угол (Closest Angle)
        Vec3 targetPos = TargetManager.getClosestAnglePoint(target, eyePos, mc.player.getYRot(), mc.player.getXRot());

        double dx = targetPos.x - eyePos.x;
        double dy = targetPos.y - eyePos.y;
        double dz = targetPos.z - eyePos.z;
        double dist = Math.sqrt(dx * dx + dz * dz);

        float idealYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0F);
        float idealPitch = (float) (-Math.toDegrees(Math.atan2(dy, dist)));

        float yawDiff = Mth.wrapDegrees(idealYaw - mc.player.getYRot());
        float pitchDiff = Mth.wrapDegrees(idealPitch - mc.player.getXRot());

        float absYaw = Math.abs(yawDiff);
        float absPitch = Math.abs(pitchDiff);

        // Плавный переход от Speed1 к Speed2 в зависимости от угла
        float yawSpeed = Mth.lerp(Math.min(absYaw / 30.0f, 1.0f), AuraConfig.aimSpeed1, AuraConfig.aimSpeed2);
        float pitchSpeed = Mth.lerp(Math.min(absPitch / 30.0f, 1.0f), AuraConfig.aimSpeed1, AuraConfig.aimSpeed2);

        float finalDeltaYaw = 0;
        float finalDeltaPitch = 0;

        // Применяем строго по выбранным осям
        if (AuraConfig.aimMode != AuraConfig.AimMode.Y_ONLY) {
            finalDeltaYaw = Mth.clamp(yawDiff, -yawSpeed, yawSpeed);
        }
        if (AuraConfig.aimMode != AuraConfig.AimMode.X_ONLY) {
            finalDeltaPitch = Mth.clamp(pitchDiff, -pitchSpeed, pitchSpeed);
        }

        // Обновляем углы (GCD-фикс для античита)
        if (AuraConfig.aimMode != AuraConfig.AimMode.Y_ONLY) {
            float newYaw = mc.player.getYRot() + finalDeltaYaw;
            newYaw = Math.round(newYaw / 0.15f) * 0.15f;
            mc.player.setYRot(newYaw);
            mc.player.yBodyRot = newYaw;
            mc.player.yHeadRot = newYaw;
        }

        if (AuraConfig.aimMode != AuraConfig.AimMode.X_ONLY) {
            float newPitch = mc.player.getXRot() + finalDeltaPitch;
            newPitch = Math.round(newPitch / 0.15f) * 0.15f;
            mc.player.setXRot(Mth.clamp(newPitch, -90.0f, 90.0f));
        }
    }
}
