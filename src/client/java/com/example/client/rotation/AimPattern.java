package com.example.client.rotation;

import java.util.ArrayList;
import java.util.List;

public class AimPattern {
    public List<float[]> steps = new ArrayList<>();
    public float startYawDiff;
    public float startPitchDiff;

    // Пустой конструктор ОБЯЗАТЕЛЕН для GSON, иначе игра крашится при загрузке
    public AimPattern() {}

    public AimPattern(float startYawDiff, float startPitchDiff) {
        this.startYawDiff = startYawDiff;
        this.startPitchDiff = startPitchDiff;
    }

    public void addStep(float deltaYaw, float deltaPitch) {
        steps.add(new float[]{deltaYaw, deltaPitch});
    }
}
