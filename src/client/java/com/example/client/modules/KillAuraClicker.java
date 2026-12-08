package com.example.client.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;

public class KillAuraClicker {

    public static void click() {
        // Если мозг не дал команду — ничего не делаем
        if (!KillAuraBrain.shouldClick) return;

        Minecraft mc = Minecraft.getInstance();
        
        // Проверяем, что игра загружена и мы в мире
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;

        // Получаем текущую зафиксированную цель
        LivingEntity target = TargetManager.getCurrentTarget();
        
        if (target != null) {
            // 1. Наносим урон (Mojang mappings: mc.gameMode.attack)
            mc.gameMode.attack(mc.player, target);
            
            // 2. Взмахиваем рукой (чтобы визуально и на сервере был свайп)
            mc.player.swing(InteractionHand.MAIN_HAND);
            
            // 3. Сбрасываем флаг, чтобы в этом тике не ударить дважды
            KillAuraBrain.shouldClick = false;
        }
    }
}
