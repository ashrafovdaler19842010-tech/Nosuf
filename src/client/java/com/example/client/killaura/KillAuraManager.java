package com.example.client.killaura;

import com.example.client.killaura.utils.FreeLookManager;

public class KillAuraManager {
    public static boolean enabled = false;

    public static void tick() {
        // Если килка выключена, принудительно выключаем Free Look
        if (!enabled) {
            FreeLookManager.enabled = false;
            return; 
        }

        // Проверка настройки Free Look в GUI
        if (!TriggerBotManager.freeLookSetting) {
            FreeLookManager.enabled = false;
        }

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
