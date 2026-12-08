package com.example.client.rotation;

import com.example.client.config.AuraConfig;
import net.minecraft.util.Mth;
import java.util.Random;

public class RotationProfile {
    private static final Random random = new Random();
    
    // Переменные для шума (чтобы дрожание было плавным, а не дерганым)
    private static float noiseTimeYaw = 0f;
    private static float noiseTimePitch = 0f;

    /**
     * Вычисляет новый угол с учетом профиля сглаживания
     * @param current Текущий угол игрока
     * @param target Идеальный угол на цель
     * @return Новый угол для установки
     */
    public static float calculateSmoothAngle(float current, float target, boolean isYaw) {
        // 1. Разница между текущим и целевым углом (кратчайший путь)
        float diff = Mth.wrapDegrees(target - current);

        // 2. Динамическая скорость (Sigmoid-подобная)
        // Если разница большая (цель далеко) - поворачиваемся быстро.
        // Если маленькая (почти навелись) - замедляемся, чтобы не проскочить.
        float speed;
        float absDiff = Math.abs(diff);
        
        if (absDiff > 30.0f) {
            speed = 0.8f; // Очень быстро (но не снэп 1.0f)
        } else if (absDiff > 10.0f) {
            speed = 0.5f; // Средняя скорость
        } else {
            speed = 0.2f; // Медленная доводка (как у человека, когда он целится)
        }

        // Применяем скорость
        float delta = diff * speed;

        // 3. Человеческая ошибка (микро-дрожание)
        // Используем синусоиду + рандом, чтобы прицел "дышал"
        noiseTimeYaw += 0.1f;
        noiseTimePitch += 0.15f;
        
        float jitter = 0f;
        if (AuraConfig.noiseStrength > 0) {
            float baseNoise = (float) Math.sin(isYaw ? noiseTimeYaw : noiseTimePitch) * AuraConfig.noiseStrength;
            float randomNoise = (random.nextFloat() - 0.5f) * (AuraConfig.noiseStrength * 0.5f);
            jitter = baseNoise + randomNoise;
        }

        // Итоговое изменение
        float result = current + delta + jitter;

        // 4. GCD-ФИКС (Критически важно для FunTime/Polar)
        // Округляем до шага 0.15, чтобы имитировать реальную сенсу мыши
        result = applyGcdFix(result, AuraConfig.gcdValue);

        return result;
    }

    /**
     * Округление угла под шаг мыши (GCD)
     */
    private static float applyGcdFix(float angle, float gcd) {
        if (gcd <= 0) return angle;
        return Math.round(angle / gcd) * gcd;
    }
}
