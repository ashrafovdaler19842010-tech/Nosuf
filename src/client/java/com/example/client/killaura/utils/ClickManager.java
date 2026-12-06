package com.example.client.killaura.utils;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;

public class ClickManager {
    private static final Minecraft mc = Minecraft.getInstance();

    public static void performRealClick(LivingEntity target) {
        if (mc.player == null || mc.gameMode == null) return;
        
        // 1. Сама атака (отправляет пакет на сервер)
        mc.gameMode.attack(mc.player, target);
        
        // 2. Анимация руки (визуал для тебя и для сервера)
        mc.player.swing(InteractionHand.MAIN_HAND, true);
    }
}
