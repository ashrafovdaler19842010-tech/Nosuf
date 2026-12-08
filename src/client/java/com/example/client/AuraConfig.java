package com.example.client.config;

import net.minecraft.client.KeyMapping;
import java.util.ArrayList;
import java.util.List;

public class AuraConfig {
    public static KeyMapping auraBind = null;
    public static boolean enabled = false;
    
    public static List<String> friends = new ArrayList<>();
    
    // Индикатор по умолчанию 87-93%
    public static float attackMinIndicator = 0.87f;
    public static float attackMaxIndicator = 0.93f;
    
    public static boolean onlySword = true;
    
    // Радиусы (наводка 4, удар 3)
    public static double targetRange = 4.0;
    public static double attackRange = 3.0;
    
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
