package com.example.client.rotation;

import com.example.client.config.AuraConfig;
import com.example.client.modules.TargetManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class RotationManager {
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

        // YAW: Плавно, но с жестким лимитом градусов за тик (чтобы не было снэпов)
        float yawDiff = Mth.wrapDegrees(idealYaw - mc.player.getYRot());
        float maxYawStep = 35.0f; // Максимум 35 градусов за тик
        float yawStep = Mth.clamp(yawDiff, -maxYawStep, maxYawStep);
        float newYaw = mc.player.getYRot() + (yawStep * 0.8f);

        // PITCH: Плавная наводка
        float pitchDiff = Mth.wrapDegrees(idealPitch - mc.player.getXRot());
        // Если мы вплотную, сильно замедляем вертикальную наводку (чтобы голова не дергалась)
        float pitchSpeed = (dist < 1.8) ? 0.15f : 0.6f; 
        float newPitch = mc.player.getXRot() + (pitchDiff * pitchSpeed);

        // GCD-фикс (обход античитов)
        float gcd = AuraConfig.gcdValue;
        newYaw = Math.round(newYaw / gcd) * gcd;
        newPitch = Math.round(newPitch / gcd) * gcd;

        mc.player.setYRot(newYaw);
        mc.player.setXRot(Mth.clamp(newPitch, -90.0f, 90.0f));
        mc.player.yBodyRot = newYaw;
        mc.player.yHeadRot = newYaw;
    }

    public static void reset() {}
}
