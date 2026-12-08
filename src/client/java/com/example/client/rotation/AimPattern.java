package com.example.client.rotation;

import java.util.ArrayList;
import java.util.List;

public class AimPattern {
    // Каждый шаг — это массив из двух элементов: [Ошибка по Yaw, Ошибка по Pitch]
    public List<float[]> steps = new ArrayList<>();
    public float startYawDiff;
    public float startPitchDiff;

    public AimPattern() {} // Для Gson

    public AimPattern(float startYawDiff, float startPitchDiff) {
        this.startYawDiff = startYawDiff;
        this.startPitchDiff = startPitchDiff;
    }

    public void addStep(float errorYaw, float errorPitch) {
        steps.add(new float[]{errorYaw, errorPitch});
    }
}
