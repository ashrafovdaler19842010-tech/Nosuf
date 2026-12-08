package com.example.client.rotation;

import com.example.client.config.AuraConfig;
import com.example.client.modules.TargetManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import java.util.Random;

public class RotationManager {
    private static LivingEntity lastTarget = null;
    private static long lastTargetChangeTime = 0;
    private static final Random random = new Random();
    private static float noiseTime = 0f;

    public static void updateRotation() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        LivingEntity target = TargetManager.getCurrentTarget();
        if (target == null || !AuraConfig.enabled) return;

        if (target != lastTarget) {
            lastTarget = target;
            lastTargetChangeTime = System.currentTimeMillis();
            return;
        }
        if (System.currentTimeMillis() - lastTargetChangeTime < 100) return; // Задержка реакции

        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        Vec3 targetPos = TargetManager.getClosestHitboxPoint(target, eyePos);

        double dx = targetPos.x - eyePos.x;
        double dy = targetPos.y - eyePos.y;
        double dz = targetPos.z - eyePos.z;
        double dist = Math.sqrt(dx * dx + dz * dz);

        float idealYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0F);
        float idealPitch = (float) (-Math.toDegrees(Math.atan2(dy, dist)));

        // --- YAW (Горизонталь) ---
        float yawDiff = Mth.wrapDegrees(idealYaw - mc.player.getYRot());
        // Ограничиваем максимальный поворот за тик (30 градусов), чтобы не было снэпов
        yawDiff = Mth.clamp(yawDiff, -30.0f, 30.0f);
        float newYaw = mc.player.getYRot() + (yawDiff * 0.7f);

        // --- PITCH (Вертикаль) ---
        float pitchDiff = Mth.wrapDegrees(idealPitch - mc.player.getXRot());
        // Если мы вплотную (внутри хитбокса), сильно замедляем вертикальную наводку
        float pitchSpeed = (dist < 1.5) ? 0.1f : 0.5f;
        float newPitch = mc.player.getXRot() + (pitchDiff * pitchSpeed);

        // Шум + GCD Фикс
        noiseTime += 0.1f;
        float jitter = (float) (Math.sin(noiseTime) * AuraConfig.noiseStrength);
        newYaw = applyGcd(newYaw + jitter, AuraConfig.gcdValue);
        newPitch = Mth.clamp(newPitch + (jitter * 0.5f), -90.0f, 90.0f);
        newPitch = applyGcd(newPitch, AuraConfig.gcdValue);

        mc.player.setYRot(newYaw);
        mc.player.setXRot(newPitch);
        mc.player.yBodyRot = newYaw;
        mc.player.yHeadRot = newYaw;
    }

    private static float applyGcd(float angle, float gcd) {
        return Math.round(angle / gcd) * gcd;
    }

    public static void reset() {
        lastTarget = null;
        lastTargetChangeTime = 0;
    }
}
