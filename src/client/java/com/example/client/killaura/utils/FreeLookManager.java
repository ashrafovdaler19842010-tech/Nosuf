package com.example.client.killaura.utils;

import net.minecraft.client.Minecraft;

public class FreeLookManager {
    public static boolean enabled = false;
    public static float yaw = 0f;
    public static float pitch = 0f;

    public static void toggle() {
        if (Minecraft.getInstance().player == null) return;
        enabled = !enabled;
        if (enabled) {
            yaw = Minecraft.getInstance().player.getYRot();
            pitch = Minecraft.getInstance().player.getXRot();
        }
    }
}
