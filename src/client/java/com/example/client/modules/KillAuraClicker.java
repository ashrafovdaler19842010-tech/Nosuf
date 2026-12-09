package com.example.client.modules;

import net.minecraft.client.Minecraft;

public class KillAuraClicker {
    public static boolean isClicking = false;

    public static void click() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options == null) return;

        // Физически зажимаем ЛКМ
        mc.options.keyAttack.setDown(true);
        isClicking = true;
    }

    // Вызывается в следующем тике, чтобы отпустить кнопку
    public static void releaseClick() {
        if (isClicking) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.options != null) {
                mc.options.keyAttack.setDown(false);
            }
            isClicking = false;
        }
    }
}
