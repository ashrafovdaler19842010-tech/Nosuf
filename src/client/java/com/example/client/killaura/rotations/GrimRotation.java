package com.example.client.killaura.rotations;

import com.example.client.killaura.utils.RotationUtils;
import net.minecraft.util.Mth;

public class GrimRotation implements IRotation {
    private float lastYaw = 0;
    private float lastPitch = 0;
    private float stepYaw = 0;
    private float stepPitch = 0;

    @Override
    public float[] calculate(float targetYaw, float targetPitch, float currentYaw, float currentPitch) {
        float yawDelta = Mth.wrapDegrees(targetYaw - currentYaw);
        float pitchDelta = Mth.wrapDegrees(targetPitch - currentPitch);

        // 1. Ограничение шага (Grim палит большие дельты)
        float maxStepYaw = 80.0F;
        float maxStepPitch = 35.0F;

        float clampedYaw = Math.min(Math.max(Math.abs(yawDelta), 1.0F), maxStepYaw);
        float clampedPitch = Math.min(Math.max(Math.abs(pitchDelta), 1.0F), maxStepPitch);

        // 2. Принудительная минимальная дельта (чтобы не палило микро-движения)
        if (Math.abs(clampedYaw - lastYaw) <= 3.0F) {
            clampedYaw = lastYaw + 3.1F;
        }
        if (Math.abs(clampedPitch - lastPitch) <= 1.5F) {
            clampedPitch = lastPitch + 1.6F;
        }

        // 3. Вычисляем новые углы
        float yaw = currentYaw + (yawDelta > 0.0F ? clampedYaw : -clampedYaw);
        float pitch = Mth.clamp(currentPitch + (pitchDelta > 0.0F ? clampedPitch : -clampedPitch), -89.0F, 89.0F);

        // 4. GCD Fix
        float gcd = RotationUtils.getGCD();
        yaw -= (yaw - currentYaw) % gcd;
        pitch -= (pitch - currentPitch) % gcd;

        // 5. Сохраняем шаги
        lastYaw = clampedYaw;
        lastPitch = clampedPitch;
        stepYaw = clampedYaw;
        stepPitch = clampedPitch;

        // 6. Дополнительная рандомизация (Grim любит плавность)
        if (Math.random() > 0.8) {
            yaw += (Math.random() - 0.5) * 0.1;
            pitch += (Math.random() - 0.5) * 0.1;
        }

        return new float[]{yaw, pitch};
    }
}
