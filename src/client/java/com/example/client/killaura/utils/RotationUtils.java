package com.example.client.killaura.utils;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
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
}
