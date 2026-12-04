package com.example.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class HudRenderer {
    public static void register() {
        HudElementRegistry.attachElementBefore(
            VanillaHudElements.CHAT,
            Identifier.fromNamespaceAndPath("nosuf", "watermark"),
            HudRenderer::render
        );
    }

    private static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            String text = "Nosuf | 26.3";
            int x = 10;
            int y = 10;
            int width = client.font.width(text);

            // Полупрозрачный черный фон
            graphics.fill(x - 4, y - 3, x + width + 4, y + 11, 0x80000000);

            // Белый текст поверх фона
            graphics.text(
                client.font,
                Component.literal(text),
                x, y, 0xFFFFFFFF
            );
        }
    }
}
