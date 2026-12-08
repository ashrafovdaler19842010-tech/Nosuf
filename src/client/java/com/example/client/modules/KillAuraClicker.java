package com.example.client.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;

public class KillAuraClicker {

    public static void click() {
        if (!KillAuraBrain.shouldClick) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;

        LivingEntity target = TargetManager.getCurrentTarget();
        
        if (target != null) {
            mc.gameMode.attack(mc.player, target);
            // Передаём анимацию взмаха из предмета в руке
            mc.player.swing(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().getAttackAnimation(), false);
            KillAuraBrain.shouldClick = false;
        }
    }
}
