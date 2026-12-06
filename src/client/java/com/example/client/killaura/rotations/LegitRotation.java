package com.example.client.killaura.rotations;

import com.example.client.killaura.utils.RotationUtils;
import net.minecraft.util.Mth;

public class LegitRotation implements IRotation {
    @Override
    public float[] calculate(float targetYaw, float targetPitch, float currentYaw, float currentPitch) {
        float shake = (float) (Math.sin(System.currentTimeMillis() / 200.0) * 0.5);
        float yaw = Mth.lerp(0.5f, currentYaw, targetYaw + shake);
        float pitch = Mth.lerp(0.5f, currentPitch, targetPitch + shake * 0.5f);
        return new float[]{yaw, Mth.clamp(pitch, -89f, 89f)};
    }
}
