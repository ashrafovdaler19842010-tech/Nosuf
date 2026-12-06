package com.example.client.killaura.utils;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

public class ClickManager {
    private static final Minecraft mc = Minecraft.getInstance();

    public static void performRealClick(LivingEntity target) {
        if (mc.player == null || mc.gameMode == null) return;
        
        // В 26.3 gameMode.attack() САМ делает и удар, и анимацию взмаха.
        // Никакой swing() вызывать не нужно, иначе будет двойная анимация.
        mc.gameMode.attack(mc.player, target);
    }
}
