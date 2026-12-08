package com.example.client.config;

import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import java.util.ArrayList;
import java.util.List;

public class AuraConfig {
    // --- Бинды и состояние ---
    public static KeyBinding auraBind = null; // Инициализируется в главном классе
    public static boolean enabled = false;    // Включена ли аура (переключается по бинду)
    
    // --- Цели и друзья ---
    public static List<String> friends = new ArrayList<>();
    
    // --- Условия атаки (Крит) ---
    public static float critMinIndicator = 0.89f; // 89%
    public static float critMaxIndicator = 0.93f; // 93%
    public static boolean onlySword = true;       // Бить только мечом
    
    // --- Условия атаки (Земля) ---
    public static float groundMinIndicator = 0.95f; // 95%
    public static float groundMaxIndicator = 1.0f;  // 100%
    public static long groundAttackDelayMs = 750;   // Задержка 750 мс на земле
    
    // --- Ротация (Обход FunTime) ---
    public static boolean smoothRotation = true;    // Плавная доводка
    public static float rotationSpeed = 180.0f;     // Градусов в секунду (для плавности)
    public static float gcdValue = 0.15f;           // Шаг GCD для FunTime
    public static float noiseStrength = 0.5f;       // Сила микро-дрожания (Perlin)

    // --- Утилиты для друзей ---
    public static boolean isFriend(String playerName) {
        return friends.contains(playerName);
    }

    public static void addFriend(String playerName) {
        if (!friends.contains(playerName)) {
            friends.add(playerName);
        }
    }

    public static void removeFriend(String playerName) {
        friends.remove(playerName);
    }
}
