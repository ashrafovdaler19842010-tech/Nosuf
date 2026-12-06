package com.example.client;

import com.example.client.killaura.KillAuraManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

public class KillAuraModule {
    public static boolean enabled = false;
    
    // Переменные Free Look (возвращены)
    public static boolean freeLookEnabled = false;
    public static float freeLookYaw = 0f;
    public static float freeLookPitch = 0f;

    public static void toggleFreeLook() {
        if (Minecraft.getInstance().player == null) return;
        freeLookEnabled = !freeLookEnabled;
        if (freeLookEnabled) {
            freeLookYaw = Minecraft.getInstance().player.getYRot();
            freeLookPitch = Minecraft.getInstance().player.getXRot();
        }
    }

    public static void tick() {
        KillAuraManager.enabled = enabled;
        KillAuraManager.tick();
    }
}
