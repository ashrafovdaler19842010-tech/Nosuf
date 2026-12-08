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
            // Бьем
            mc.gameMode.attack(mc.player, target);
            // Взмахиваем рукой (обязательно для визуала и сервера)
            mc.player.swing(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().getAttackAnimation(), false);
            
            // Сбрасываем флаг, чтобы не ударить дважды за тик
            KillAuraBrain.shouldClick = false;
        }
    }
}
