package com.example.client.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;

public class KillAuraClicker {
    public static void click() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.gameMode == null) return;

        LivingEntity target = TargetManager.getCurrentTarget();
        if (target != null) {
            // 1. Имитируем физическое нажатие ЛКМ
            mc.options.keyAttack.setDown(true);
            
            // 2. Наносим урон (сервер получит пакет INTERACT_ENTITY)
            mc.gameMode.attack(mc.player, target);
            
            // 3. Взмахиваем рукой (сервер получит пакет ANIMATION/SWING)
            mc.player.swing(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().getAttackAnimation(), false);
            
            // 4. Мгновенно отпускаем кнопку, чтобы не было залипания
            mc.options.keyAttack.setDown(false);
        }
    }
}
