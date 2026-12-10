package com.example.client.config;

import net.minecraft.client.KeyMapping;
import java.util.ArrayList;
import java.util.List;

public class AuraConfig {
    public static KeyMapping auraBind = null;
    public static boolean enabled = false;
    
    public static List<String> friends = new ArrayList<>();
    
    // Настройки аим-ассиста
    public static double aimRange = 3.765;
    public static float aimSpeed1 = 20.43f;
    public static float aimSpeed2 = 40.31f;
    
    // Режим осей (XY, X_ONLY, Y_ONLY)
    public enum AimMode { XY, X_ONLY, Y_ONLY }
    public static AimMode aimMode = AimMode.XY;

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
