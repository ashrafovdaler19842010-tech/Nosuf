package com.example.client.config;

import net.minecraft.client.KeyMapping;
import java.util.ArrayList;
import java.util.List;

public class AuraConfig {
    public static KeyMapping auraBind = null;
    public static boolean enabled = false;
    
    public static List<String> friends = new ArrayList<>();
    
    // Индикатор атаки (89-93% по умолчанию, меняется командой aura attack)
    public static float attackMinIndicator = 0.89f;
    public static float attackMaxIndicator = 0.93f;
    
    public static boolean onlySword = true;
    
    // Радиусы
    public static double targetRange = 4.0; // Наводка
    public static double attackRange = 3.0; // Удар
    
    // Ротация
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
