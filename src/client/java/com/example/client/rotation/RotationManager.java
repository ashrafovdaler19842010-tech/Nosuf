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

        // Фактор дистанции (0 - вплотную, 1 - далеко)
        float distFactor = (float) Mth.clamp((dist - 1.0) / 3.0, 0.0, 1.0);

        // --- YAW ---
        float yawDiff = Mth.wrapDegrees(idealYaw - mc.player.getYRot());
        float absYawDiff = Math.abs(yawDiff);
        float angleFactorY = Mth.clamp(absYawDiff / 90.0f, 0.0f, 1.0f);
        
        // От 0.15 (медленно) до 0.75 (быстро, но не снэп)
        float yawSpeed = 0.15f + 0.6f * Math.max(distFactor, angleFactorY);
        yawSpeed += (Math.random() - 0.5) * 0.02f;
        
        float newYaw = mc.player.getYRot() + (yawDiff * yawSpeed);

        // --- PITCH ---
        float pitchDiff = Mth.wrapDegrees(idealPitch - mc.player.getXRot());
        float absPitchDiff = Math.abs(pitchDiff);
        float angleFactorP = Mth.clamp(absPitchDiff / 45.0f, 0.0f, 1.0f);
        
        // От 0.2 до 0.85
        float pitchSpeed = 0.2f + 0.65f * Math.max(distFactor, angleFactorP);
        pitchSpeed += (Math.random() - 0.5) * 0.02f;
        
        float newPitch = mc.player.getXRot() + (pitchDiff * pitchSpeed);

        // GCD-фикс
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
