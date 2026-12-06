package com.example.client.killaura.utils;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class ClickManager {
    private static final Minecraft mc = Minecraft.getInstance();

    public static void performRealClick(LivingEntity target) {
        if (mc.player == null || mc.gameMode == null) return;
        
        // 1. Атака (отправляет пакет на сервер)
        mc.gameMode.attack(mc.player, target);
        
        // 2. Анимация руки (Правильная для 26.3)
        mc.player.swing(InteractionHand.MAIN_HAND, Player.SwingAnimation.WHACK, true);
    }
}
