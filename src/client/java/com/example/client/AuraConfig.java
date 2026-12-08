package com.example.client.config;

import net.minecraft.client.KeyMapping;
import com.mojang.blaze3d.platform.InputConstants;
import java.util.ArrayList;
import java.util.List;

public class AuraConfig {
    public static KeyMapping auraBind = null;
    public static boolean enabled = false;
    
    public static List<String> friends = new ArrayList<>();
    
    public static float critMinIndicator = 0.89f;
    public static float critMaxIndicator = 0.93f;
    public static boolean onlySword = true;
    
    public static float groundMinIndicator = 0.95f;
    public static float groundMaxIndicator = 1.0f;
    public static long groundAttackDelayMs = 750;
    
    public static boolean smoothRotation = true;
    public static float rotationSpeed = 180.0f;
    public static float gcdValue = 0.15f;
    public static float noiseStrength = 0.5f;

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
