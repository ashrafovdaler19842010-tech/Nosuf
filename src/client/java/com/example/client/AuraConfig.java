package com.example.client.config;

import net.minecraft.client.KeyMapping;
import java.util.ArrayList;
import java.util.List;

public class AuraConfig {
    public static KeyMapping auraBind = null;
    public static boolean enabled = false;
    
    public static List<String> friends = new ArrayList<>();
    
    // Кулдаун атаки 87-93% (проверяем только нижнюю границу, чтобы не пропустить)
    public static float attackMinIndicator = 0.87f;
    public static float attackMaxIndicator = 0.93f;
    
    // РАДИУСЫ
    public static double targetRange = 4.5; // Наводка (начинает вести камеру)
    public static double attackRange = 3.0; // Удар (дистанция атаки)
    
    public static float gcdValue = 0.15f;
    public static float noiseStrength = 0.4f;

    public static boolean isFriend(String playerName) {
        return friends.contains(playerName);
    }
    public static void addFriend(String playerName) {
        if (!friends.contains(playerName)) friends.add(playerName);
    }
    public static void removeFriend(String playerName) {
        friends.remove(playerName);
    }
}
