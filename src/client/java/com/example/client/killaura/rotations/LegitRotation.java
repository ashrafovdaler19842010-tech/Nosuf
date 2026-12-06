package com.example.client.killaura.rotations;

import com.example.client.killaura.utils.RotationUtils;
import net.minecraft.util.Mth;

public class LegitRotation implements IRotation {
    private float lastYaw, lastPitch;
    private long lastUpdate = 0;

    @Override
    public float[] calculate(float targetYaw, float targetPitch, float currentYaw, float currentPitch) {
        long now = System.currentTimeMillis();
        if (lastUpdate == 0) lastUpdate = now;
        
        float deltaTime = (now - lastUpdate) / 1000f; // Время в секундах
        lastUpdate = now;

        // 1. Ограничиваем скорость (как мышка в руках)
        float yawSpeed = 120f * deltaTime;
        float pitchSpeed = 80f * deltaTime;

        float yawDelta = Mth.wrapDegrees(targetYaw - currentYaw);
        float pitchDelta = Mth.wrapDegrees(targetPitch - currentPitch);

        // 2. Плавный Lerp
        float yaw = currentYaw + Math.min(Math.abs(yawDelta), yawSpeed) * Math.signum(yawDelta);
        float pitch = currentPitch + Math.min(Math.abs(pitchDelta), pitchSpeed) * Math.signum(pitchDelta);

        // 3. Делаем "человеческую" тряску
        float shakeX = (float) (Math.sin(now / 200.0) * 0.5);
        float shakeY = (float) (Math.cos(now / 250.0) * 0.3);
        
        yaw += shakeX;
        pitch += shakeY;

        // 4. GCD Fix
        float gcd = RotationUtils.getGCD();
        yaw -= (yaw - currentYaw) % gcd;
        pitch -= (pitch - currentPitch) % gcd;

        return new float[]{yaw, Mth.clamp(pitch, -89f, 89f)};
    }
}
