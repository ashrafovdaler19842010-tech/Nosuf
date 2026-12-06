package com.example.client.killaura.rotations;

public interface IRotation {
    float[] calculate(float targetYaw, float targetPitch, float currentYaw, float currentPitch);
}
