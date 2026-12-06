package com.example.client;

import com.example.client.killaura.KillAuraManager;

public class KillAuraModule {
    public static boolean enabled = false;

    public static void tick() {
        KillAuraManager.enabled = enabled;
        KillAuraManager.tick();
    }
}
