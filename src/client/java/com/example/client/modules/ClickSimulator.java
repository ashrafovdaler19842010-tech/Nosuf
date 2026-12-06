package com.example.client.modules;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

public class ClickSimulator {
    private static final Minecraft mc = Minecraft.getInstance();

    public static void simulateLeftClick() {
        if (mc.options == null) return;
        KeyMapping attackKey = mc.options.keyAttack;
        KeyMapping.click(attackKey.getKey());
    }
}
