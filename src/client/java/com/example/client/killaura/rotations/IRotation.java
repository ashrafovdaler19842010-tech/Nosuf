package com.example.client.killaura.rotations;

import com.example.client.killaura.utils.RotationUtils;
import net.minecraft.util.Mth;

public class FunTimeRotation implements IRotation {
    @Override
    public float[] calculate(float targetYaw, float targetPitch, float currentYaw, float currentPitch) {
        float yawDelta = Mth.wrapDegrees(targetYaw - currentYaw);
        float pitchDelta = Mth.wrapDegrees(targetPitch - currentPitch);
        
        float yawSpeed = Math.min(Math.max(Math.abs(yawDelta), 1.0f), 80.0f * 2.5f);
        float pitchSpeed = Math.min(Math.max(Math.abs(pitchDelta), 1.0f), 35.0f * 2.5f);
        
        float yaw = currentYaw + (yawDelta > 0 ? yawSpeed : -yawSpeed);
        float pitch = Mth.clamp(currentPitch + (pitchDelta > 0 ? pitchSpeed : -pitchSpeed), -89.0f, 89.0f);

        float gcd = RotationUtils.getGCD();
        yaw -= (yaw - currentYaw) % (gcd * (float)(Math.random() * 0.01f + 0.995f));
        pitch -= (pitch - currentPitch) % (gcd * (float)(Math.random() * 0.01f + 0.995f));

        return new float[]{yaw, pitch};
    }
}
