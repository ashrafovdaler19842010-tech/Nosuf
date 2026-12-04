package com.example.client;

import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class HudRenderer {
    public static void register() {
        HudRenderCallback.EVENT.register((guiGraphics, deltaTracker) -> {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null && !client.options.hideGui) {
                String text = "Nosuf | 26.3";
                int x = 10;
                int y = 10;
                int width = client.font.width(text);

                // Полупрозрачный черный фон под текстом
                guiGraphics.fill(x - 4, y - 3, x + width + 4, y + 11, 0x80000000);

                // Белый текст поверх фона
                guiGraphics.drawString(
                    client.font,
                    Component.literal(text),
                    x, y, 0xFFFFFFFF
                );
            }
        });
    }
}
