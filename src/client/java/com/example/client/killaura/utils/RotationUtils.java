package com.example.client.killaura.utils;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.security.SecureRandom;

public class RotationUtils {
    private static final Minecraft mc = Minecraft.getInstance();
    private static final SecureRandom random = new SecureRandom();

    public static float getGCD() {
        double sensitivity = mc.options.sensitivity().get();
        double f = sensitivity * 0.6 + 0.2;
        return (float) (f * f * f * 8.0 * 0.15);
    }

    public static float wrapLerp(float step, float input, float target) {
        return input + step * Mth.wrapDegrees(target - input);
    }

    public static float randomLerp(float min, float max) {
        return min + random.nextFloat() * (max - min);
    }

    public static float[] calculateAngles(Vec3 eyePos, Vec3 targetPos) {
        double dx = targetPos.x - eyePos.x;
        double dy = targetPos.y - eyePos.y;
        double dz = targetPos.z - eyePos.z;
        double dist = Math.sqrt(dx * dx + dz * dz);

        float yaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0f;
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, dist));
        return new float[]{yaw, pitch};
    }

    public static float getSensitivity(float rotation) {
        float gcd = getGCD();
        return Math.round(rotation / gcd) * gcd;
    }

    public static float[] applyBezier(float currentYaw, float currentPitch, float targetYaw, float targetPitch, float t) {
        // Сложная кривая Безье для сверхплавных поворотов
        float control1X = currentYaw + (targetYaw - currentYaw) * 0.3f;
        float control1Y = currentPitch + (targetPitch - currentPitch) * 0.3f;
        float control2X = currentYaw + (targetYaw - currentYaw) * 0.7f;
        float control2Y = currentPitch + (targetPitch - currentPitch) * 0.7f;

        float u = 1 - t;
        float tt = t * t;
        float uu = u * u;
        float uuu = uu * u;
        float ttt = tt * t;

        float yaw = uuu * currentYaw + 3 * uu * t * control1X + 3 * u * tt * control2X + ttt * targetYaw;
        float pitch = uuu * currentPitch + 3 * uu * t * control1Y + 3 * u * tt * control2Y + ttt * targetPitch;

        return new float[]{yaw, pitch};
    }
}
