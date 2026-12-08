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

        // --- YAW (горизонталь) ---
        float yawDiff = Mth.wrapDegrees(idealYaw - mc.player.getYRot());
        float absYawDiff = Math.abs(yawDiff);
        
        // Плавный переход от 0.35 до 0.9 без резких скачков
        float yawSpeed = 0.35f + (absYawDiff / 180.0f) * 0.55f;
        yawSpeed = Mth.clamp(yawSpeed, 0.35f, 0.9f);
        yawSpeed += (Math.random() - 0.5) * 0.02f; 
        
        float newYaw = mc.player.getYRot() + (yawDiff * yawSpeed);

        // --- PITCH (вертикаль) ---
        float pitchDiff = Mth.wrapDegrees(idealPitch - mc.player.getXRot());
        float absPitchDiff = Math.abs(pitchDiff);
        
        // По Y ускоренно (от 0.45 до 0.95), чтобы успевать за резкими движениями
        float pitchSpeed = 0.45f + (absPitchDiff / 90.0f) * 0.5f;
        pitchSpeed = Mth.clamp(pitchSpeed, 0.45f, 0.95f);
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
