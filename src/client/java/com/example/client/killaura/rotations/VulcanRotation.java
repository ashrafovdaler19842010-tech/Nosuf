package com.example.client.killaura.rotations;

import com.example.client.killaura.utils.RotationUtils;
import net.minecraft.util.Mth;

public class VulcanRotation implements IRotation {
    private float progress = 0f;
    private long lastTime = System.currentTimeMillis();
    private float startYaw, startPitch;

    @Override
    public float[] calculate(float targetYaw, float targetPitch, float currentYaw, float currentPitch) {
        long now = System.currentTimeMillis();
        if (progress == 0) {
            startYaw = currentYaw;
            startPitch = currentPitch;
            lastTime = now;
        }

        // 1. Обновляем прогресс (от 0 до 1)
        progress += (now - lastTime) / 1000f; // 1 секунда на поворот
        lastTime = now;
        
        if (progress > 1f) {
            progress = 1f;
        }

        // 2. Используем кривую Безье для плавности
        float[] angles = RotationUtils.applyBezier(startYaw, startPitch, targetYaw, targetPitch, progress);

        // 3. Добавляем тряску (Vulcan фиксит резкие движения)
        float shake = (float) Math.sin(now / 100.0) * 2.5f;
        angles[0] += shake;
        angles[1] += shake * 0.5f;

        // 4. GCD Fix
        float gcd = RotationUtils.getGCD();
        angles[0] -= (angles[0] - currentYaw) % gcd;
        angles[1] -= (angles[1] - currentPitch) % gcd;

        return angles;
    }
}
