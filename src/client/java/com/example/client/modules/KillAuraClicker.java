package com.example.client.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;

public class KillAuraClicker {
    public static void click() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;

        LivingEntity target = TargetManager.getCurrentTarget();
        
        // Строго 3 блока в момент удара
        if (target != null && mc.player.distanceToSqr(target) <= 9.0) {
            mc.gameMode.attack(mc.player, target);
            mc.player.swing(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().getAttackAnimation(), false);
        }
    }
}
