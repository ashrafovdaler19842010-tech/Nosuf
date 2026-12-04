package com.example.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.Arrays;
import java.util.List;

public class HudRenderer {

    private static final int BG_COLOR = 0x80000000;
    private static final int HEADER_COLOR = 0xFF2D2D2D;
    private static final int TEXT_COLOR = 0xFFFFFFFF;
    private static final int TAB_WIDTH = 120;
    private static final int TAB_HEIGHT = 200;
    private static final int SPACING = 10;

    private static final List<String> COMBAT = Arrays.asList("Anti Bot", "Attack Aura", "Auto Explosion", "Auto Swap", "Auto Totem");
    private static final List<String> MOVEMENT = Arrays.asList("Air Jump", "Auto Jump", "Edge Jump", "Elytra Target", "Flight");
    private static final List<String> VISUALS = Arrays.asList("Ambience", "Animations", "Arrows", "Aspect Ratio");
    private static final List<String> PLAYER = Arrays.asList("Anti AFK", "Auto Armor", "Auto Buy", "Auto Eat");
    private static final List<String> MISC = Arrays.asList("Air Place", "Auto Accept", "Auto Auth");

    public static void register() {
        // Регистрируем HUD-элемент, который будет отрисовываться после хотбара
        HudElementRegistry.attachElementAfter(
            VanillaHudElements.HOTBAR,
            ResourceLocation.fromNamespaceAndPath("nosuf", "cheat_hud"),
            HudRenderer::render
        );
    }

    private static void render(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft client = Minecraft.getInstance();
        // В 26.3 скрытие HUD проверяется через client.gui.hud.isHidden()
        if (client.player == null || client.gui.hud.isHidden()) return;

        int w = graphics.guiWidth();
        int h = graphics.guiHeight();

        int totalW = (TAB_WIDTH * 5) + (SPACING * 4);
        int startX = (w - totalW) / 2;
        int startY = (h - TAB_HEIGHT) / 2;

        drawTab(graphics, client, "Combat", COMBAT, startX, startY);
        drawTab(graphics, client, "Movement", MOVEMENT, startX + TAB_WIDTH + SPACING, startY);
        drawTab(graphics, client, "Visuals", VISUALS, startX + (TAB_WIDTH + SPACING) * 2, startY);
        drawTab(graphics, client, "Player", PLAYER, startX + (TAB_WIDTH + SPACING) * 3, startY);
        drawTab(graphics, client, "Miscellaneous", MISC, startX + (TAB_WIDTH + SPACING) * 4, startY);
    }

    private static void drawTab(GuiGraphicsExtractor g, Minecraft client, String title, List<String> modules, int x, int y) {
        g.fill(x, y, x + TAB_WIDTH, y + TAB_HEIGHT, BG_COLOR);
        g.fill(x, y, x + TAB_WIDTH, y + 20, HEADER_COLOR);

        int titleW = client.font.width(title);
        // В 26.3 для текста используется graphics.text(...)
        g.text(client.font, Component.literal(title), x + (TAB_WIDTH - titleW) / 2, y + 6, TEXT_COLOR, false);

        int curY = y + 25;
        for (String mod : modules) {
            if (curY + 15 > y + TAB_HEIGHT - 5) break;
            int modW = client.font.width(mod);
            g.text(client.font, Component.literal(mod), x + (TAB_WIDTH - modW) / 2, curY, 0xFFCCCCCC, false);
            curY += 18;
        }
    }
}
