package com.example.client.killaura;

public class KillAuraManager {
    public static boolean enabled = false;

    public static void tick() {
        if (!enabled) return;

        // 1. Ищем цель
        TargetManager.update();
        
        // 2. Крутим тело на цель
        if (TargetManager.target != null) {
            RotationManager.updateRotation(TargetManager.target);
        }

        // 3. Бьем, если смотрим
        TriggerBotManager.update();
    }
}
