package com.example.client.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;

public class KillAuraClicker {
    public static void click(LivingEntity target) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null || target == null) return;
        
        mc.gameMode.attack(mc.player, target);
        mc.player.swing(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().getAttackAnimation(), false);
    }
}
