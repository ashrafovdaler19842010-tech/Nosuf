package com.example.client.killaura;

public class KillAuraManager {
    public static boolean enabled = false;

    public static void tick() {
        if (!enabled) return;

        TargetManager.update();
        
        if (TargetManager.target != null) {
            RotationManager.updateRotation(TargetManager.target);
        }

        TriggerBotManager.update();
    }
}
