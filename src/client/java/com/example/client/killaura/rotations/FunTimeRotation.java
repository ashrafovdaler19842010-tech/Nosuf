package com.example.client.killaura.rotations;

import com.example.client.killaura.utils.RotationUtils;
import net.minecraft.util.Mth;

public class FunTimeRotation implements IRotation {
    private float lastYaw;
    private float lastPitch;
    private long lastUpdate = System.currentTimeMillis();

    @Override
    public float[] calculate(float targetYaw, float targetPitch, float currentYaw, float currentPitch) {
        long time = System.currentTimeMillis();
        long delta = time - lastUpdate;
        lastUpdate = time;

        // 1. Вычисляем разницу
        float yawDelta = Mth.wrapDegrees(targetYaw - currentYaw);
        float pitchDelta = Mth.wrapDegrees(targetPitch - currentPitch);

        // 2. Ограничиваем скорость (FunTime фиксит моментальные снапы)
        float yawSpeed = Math.min(Math.max(Math.abs(yawDelta), 1.0f), 80.0f * 2.5f);
        float pitchSpeed = Math.min(Math.max(Math.abs(pitchDelta), 1.0f), 35.0f * 2.5f);

        // 3. Синусоидальная тряска (как рука человека)
        float shakeIntensity = 0.2f;
        float shakeFrequency = 0.02f;
        float shakeX = 0, shakeY = 0;

        if (time % Math.max(1, (int) (shakeFrequency * 10)) == 0) {
            shakeX = (float) (Math.random() - 0.1) * shakeIntensity;
            shakeY = (float) (Math.random() - 0.5) * shakeIntensity;
        }

        // 4. Круговое движение (чтобы обойти паттерны античитов)
        float circleAmplitude = 13.4f;
        float circleSpeed = 1.2f;
        float circleTime = (time / 1000f) * circleSpeed;
        float circleX = (float) Math.sin(circleTime) * circleAmplitude;
        float circleY = (float) Math.cos(circleTime) * circleAmplitude;

        // 5. Собираем всё вместе
        float yaw = currentYaw + (yawDelta > 0 ? yawSpeed : -yawSpeed);
        float pitch = Mth.clamp(currentPitch + (pitchDelta > 0 ? pitchSpeed : -pitchSpeed), -89.0f, 89.0f);

        yaw += shakeX + circleX;
        pitch += shakeY + circleY;

        // 6. GCD Fix (Округление под сенсу игрока)
        float gcd = RotationUtils.getGCD();
        float gcdRandomizer = (float) (Math.random() * 0.01f + 0.995f);
        yaw -= (yaw - currentYaw) % (gcd * gcdRandomizer);
        pitch -= (pitch - currentPitch) % (gcd * gcdRandomizer);

        // 7. Финальный clamp
        yaw = currentYaw + Mth.clamp(yaw - currentYaw, -46.0f, 46.0f);
        pitch = Mth.clamp(currentPitch + Mth.clamp(pitch - currentPitch, -42.0f, 42.0f), -89.0f, 89.0f);

        // 8. Сохраняем для следующего тика
        lastYaw = yaw;
        lastPitch = pitch;

        return new float[]{yaw, pitch};
    }
}
