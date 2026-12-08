package com.example.client.rotation;

import com.example.client.config.AuraConfig;
import com.example.client.modules.TargetManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class RotationManager {
    
    private static LivingEntity lastTarget = null;
    private static long lastTargetChangeTime = 0;

    public static void updateRotation() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        LivingEntity target = TargetManager.getCurrentTarget();
        
        if (target == null || !AuraConfig.enabled) {
            return;
        }

        // 1. ЗАДЕРЖКА РЕАКЦИИ
        if (target != lastTarget) {
            lastTarget = target;
            lastTargetChangeTime = System.currentTimeMillis();
            return;
        }
        
        if (System.currentTimeMillis() - lastTargetChangeTime < 100) {
            return;
        }

        // 2. ВЫЧИСЛЕНИЕ УГЛОВ
        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        Vec3 targetPos = TargetManager.getClosestHitboxPoint(target, eyePos);

        double dx = targetPos.x - eyePos.x;
        double dy = targetPos.y - eyePos.y;
        double dz = targetPos.z - eyePos.z;
        double dist = Math.sqrt(dx * dx + dz * dz);

        float idealYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0F);
        float idealPitch = (float) (-Math.toDegrees(Math.atan2(dy, dist)));

        // 3. ПРИМЕНЕНИЕ ПРОФИЛЯ (RotationProfile)
        float newYaw = RotationProfile.calculateSmoothAngle(mc.player.getYRot(), idealYaw, true);
        float newPitch = RotationProfile.calculateSmoothAngle(mc.player.getXRot(), idealPitch, false);

        newPitch = Mth.clamp(newPitch, -90.0f, 90.0f);

        // 4. ПРИМЕНЕНИЕ РОТАЦИИ
        mc.player.setYRot(newYaw);
        mc.player.setXRot(newPitch);
        
        mc.player.yBodyRot = newYaw;
        mc.player.yHeadRot = newYaw;
    }

    public static void reset() {
        lastTarget = null;
        lastTargetChangeTime = 0;
    }
}
