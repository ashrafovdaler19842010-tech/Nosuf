package com.example.client.killaura.rotations;

import com.example.client.killaura.utils.RotationUtils;
import net.minecraft.util.Mth;

public class VulcanRotation implements IRotation {
    @Override
    public float[] calculate(float targetYaw, float targetPitch, float currentYaw, float currentPitch) {
        float speed = RotationUtils.randomLerp(0.3F, 0.6F);
        float cos = (float) Math.cos(System.currentTimeMillis() / 100D);
        float sin = (float) Math.sin(System.currentTimeMillis() / 100D);
        
        float shakeX = cos * 2.5f + RotationUtils.randomLerp(1.5f, 3.5f);
        float shakeY = sin * 2.5f + RotationUtils.randomLerp(0.5f, 2.0f);

        float yaw = RotationUtils.wrapLerp(speed, currentYaw, targetYaw + shakeX);
        float pitch = RotationUtils.wrapLerp(speed / 2F, currentPitch, targetPitch + shakeY);
        
        return new float[]{yaw, Mth.clamp(pitch, -60F, 60F)};
    }
}
