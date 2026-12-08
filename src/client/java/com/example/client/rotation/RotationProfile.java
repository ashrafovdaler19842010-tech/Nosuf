package com.example.client.rotation;

import com.example.client.config.AuraConfig;
import net.minecraft.util.Mth;
import java.util.Random;

public class RotationProfile {
    private static final Random random = new Random();
    private static float noiseTimeYaw = 0f;
    private static float noiseTimePitch = 0f;
    private static float saccadeTimer = 0f;

    public static float calculateSmoothAngle(float current, float target, boolean isYaw) {
        float diff = Mth.wrapDegrees(target - current);
        float absDiff = Math.abs(diff);

        // 1. Динамическая скорость (Sigmoid-подобная)
        float speed;
        if (absDiff > 30.0f) speed = 0.75f; // Чуть быстрее для дальних углов
        else if (absDiff > 10.0f) speed = 0.45f;
        else speed = 0.15f + (random.nextFloat() * 0.1f); // Рандомизируем скорость доводки

        float delta = diff * speed;

        // 2. Органический шум (Perlin-подобный) + Саккады
        noiseTimeYaw += 0.05f;
        noiseTimePitch += 0.07f;
        saccadeTimer += 0.1f;
        
        float jitter = 0f;
        if (AuraConfig.noiseStrength > 0) {
            // Базовый шум
            float baseNoise = (float) (Math.sin(isYaw ? noiseTimeYaw : noiseTimePitch) * AuraConfig.noiseStrength);
            // Случайный шум
            float randomNoise = (random.nextFloat() - 0.5f) * (AuraConfig.noiseStrength * 1.5f);
            
            // Саккадический "срыв" (редкий, но резкий)
            if (saccadeTimer > 5.0f && random.nextFloat() < 0.05f) {
                jitter = (random.nextBoolean() ? 1 : -1) * (2.0f + random.nextFloat() * 2.0f);
                saccadeTimer = 0f;
            } else {
                jitter = baseNoise + randomNoise;
            }
        }

        float result = current + delta + jitter;
        return applyGcdFix(result, AuraConfig.gcdValue);
    }

    private static float applyGcdFix(float angle, float gcd) {
        if (gcd <= 0) return angle;
        return Math.round(angle / gcd) * gcd;
    }
}
