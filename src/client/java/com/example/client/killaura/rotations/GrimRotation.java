package com.example.client.killaura.rotations;

import com.example.client.killaura.utils.RotationUtils;
import net.minecraft.util.Mth;

public class GrimRotation implements IRotation {
    private float lastYaw = 0;
    
    @Override
    public float[] calculate(float targetYaw, float targetPitch, float currentYaw, float currentPitch) {
        float yawDelta = Mth.wrapDegrees(targetYaw - currentYaw);
        float pitchDelta = Mth.wrapDegrees(targetPitch - currentPitch);
        
        float clampedYaw = Math.min(Math.max(Math.abs(yawDelta), 1.0F), 80.0F);
        float clampedPitch = Math.min(Math.max(Math.abs(pitchDelta), 1.0F), 35.0F);

        if (Math.abs(clampedYaw - lastYaw) <= 3.0F) clampedYaw = lastYaw + 3.1F;
        lastYaw = clampedYaw;

        float yaw = currentYaw + (yawDelta > 0.0F ? clampedYaw : -clampedYaw);
        float pitch = Mth.clamp(currentPitch + (pitchDelta > 0.0F ? clampedPitch : -clampedPitch), -89.0F, 89.0F);

        float gcd = RotationUtils.getGCD();
        yaw -= (yaw - currentYaw) % gcd;
        pitch -= (pitch - currentPitch) % gcd;

        return new float[]{yaw, pitch};
    }
}
