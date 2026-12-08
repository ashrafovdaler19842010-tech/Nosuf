package com.example.client.rotation;

import java.util.ArrayList;
import java.util.List;

public class AimPattern {
    // Каждый шаг — это массив из двух элементов: [процент пройденного пути Yaw, Pitch]
    public List<float[]> steps = new ArrayList<>();
    public float startYawDiff;
    public float startPitchDiff;

    public AimPattern() {} // Для Gson

    public AimPattern(float startYawDiff, float startPitchDiff) {
        this.startYawDiff = startYawDiff;
        this.startPitchDiff = startPitchDiff;
    }

    public void addStep(float ratioYaw, float ratioPitch) {
        steps.add(new float[]{ratioYaw, ratioPitch});
    }
}
