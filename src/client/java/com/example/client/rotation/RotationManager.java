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
        
        // Скорость 1 (доводка) и Скорость 2 (быстрый разворот)
        float aimSpeed1X = 0.35f; 
        float aimSpeed2X = 0.85f; 
        
        float yawSpeed = (absYawDiff > 20.0f) ? aimSpeed2X : aimSpeed1X;
        yawSpeed += (Math.random() - 0.5) * 0.05f; // Легкий рандом
        yawSpeed = Mth.clamp(yawSpeed, 0.1f, 0.95f); 
        
        float newYaw = mc.player.getYRot() + (yawDiff * yawSpeed);

        // --- PITCH (вертикаль) ---
        float pitchDiff = Mth.wrapDegrees(idealPitch - mc.player.getXRot());
        float absPitchDiff = Math.abs(pitchDiff);
        
        // Скорость 1 и 2 для Y
        float aimSpeed1Y = 0.25f; 
        float aimSpeed2Y = 0.7f;  
        
        float pitchSpeed;
        if (dist < 1.8) {
            // Вплотную замедляем, чтобы голова не дёргалась
            pitchSpeed = 0.08f;
        } else {
            pitchSpeed = (absPitchDiff > 15.0f) ? aimSpeed2Y : aimSpeed1Y;
        }
        pitchSpeed += (Math.random() - 0.5) * 0.03f;
        pitchSpeed = Mth.clamp(pitchSpeed, 0.05f, 0.85f);
        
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
