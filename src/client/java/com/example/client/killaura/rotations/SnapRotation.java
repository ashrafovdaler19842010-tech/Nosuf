package com.example.client.killaura.rotations;

import com.example.client.killaura.utils.RotationUtils;
import net.minecraft.util.Mth;

public class SnapRotation implements IRotation {
    @Override
    public float[] calculate(float targetYaw, float targetPitch, float currentYaw, float currentPitch) {
        float gcd = RotationUtils.getGCD();
        float yaw = targetYaw - (targetYaw - currentYaw) % gcd;
        float pitch = Mth.clamp(targetPitch - (targetPitch - currentPitch) % gcd, -89f, 89f);
        return new float[]{yaw, pitch};
    }
}
