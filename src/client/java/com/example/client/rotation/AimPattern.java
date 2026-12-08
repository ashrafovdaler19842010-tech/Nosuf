package com.example.client.rotation;

import java.util.ArrayList;
import java.util.List;

public class AimPattern {
    // Каждый шаг — это массив из двух элементов: [deltaYaw, deltaPitch]
    public List<float[]> steps = new ArrayList<>();
    
    // Начальная разница углов, при которой был записан паттерн
    public float startYawDiff;
    public float startPitchDiff;

    public AimPattern(float startYawDiff, float startPitchDiff) {
        this.startYawDiff = startYawDiff;
        this.startPitchDiff = startPitchDiff;
    }

    public void addStep(float deltaYaw, float deltaPitch) {
        steps.add(new float[]{deltaYaw, deltaPitch});
    }
}
