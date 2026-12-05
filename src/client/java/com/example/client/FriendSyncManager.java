package com.example.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class FriendSyncManager {
    public static boolean syncEnabled = true;
    private static final List<String> FRIENDS = new ArrayList<>();

    public static class HudElementConfig {
        public final String id;
        public final String label;
        public float x;
        public float y;
        public float scale;
        public final int baseWidth;
        public final int baseHeight;

        public HudElementConfig(String id, String label, float x, float y, float scale, int baseWidth, int baseHeight) {
            this.id = id;
            this.label = label;
            this.x = x;
            this.y = y;
            this.scale = scale;
            this.baseWidth = baseWidth;
            this.baseHeight = baseHeight;
        }
    }

    public static final Map<String, HudElementConfig> HUD_ELEMENTS = new LinkedHashMap<>();

    static {
        HUD_ELEMENTS.put("Watermark",   new HudElementConfig("Watermark",   "Watermark",    10f,  10f,  1.0f, 118, 18));
        HUD_ELEMENTS.put("TargetHUD",   new HudElementConfig("TargetHUD",   "TargetHUD",    10f,  36f,  1.0f, 145, 44));
        HUD_ELEMENTS.put("FriendHUD",   new HudElementConfig("FriendHUD",   "Friend HUD",   10f,  88f,  1.0f, 158, 66));
        HUD_ELEMENTS.put("FriendArrow", new HudElementConfig("FriendArrow", "Friend Arrow", 220f, 34f,  1.0f, 38,  44));
    }

    public static boolean isFriend(String name) {
        if (name == null) return false;
        for (String f : FRIENDS) {
            if (f.equalsIgnoreCase(name)) return true;
        }
        return false;
    }

    public static boolean addFriend(String name) {
        String clean = name.trim();
        if (clean.isEmpty() || isFriend(clean)) return false;
        FRIENDS.add(clean);
        return true;
    }

    public static boolean removeFriend(String name) {
        return FRIENDS.removeIf(f -> f.equalsIgnoreCase(name.trim()));
    }

    public static List<String> getFriends() {
        return FRIENDS;
    }

    public static AbstractClientPlayer findTrackedFriend(Minecraft client) {
        if (!syncEnabled || client.level == null || client.player == null) return null;
        return client.level.players().stream()
                .filter(p -> p != client.player)
                .filter(p -> isFriend(p.getName().getString()))
                .min(Comparator.comparingDouble(p -> p.distanceToSqr(client.player)))
                .orElse(null);
    }

    public static AbstractClientPlayer findOnlineFriendByName(Minecraft client, String name) {
        if (client.level == null || client.player == null || name == null) return null;
        for (AbstractClientPlayer p : client.level.players()) {
            if (p != client.player && p.getName().getString().equalsIgnoreCase(name)) {
                return p;
            }
        }
        return null;
    }
}
