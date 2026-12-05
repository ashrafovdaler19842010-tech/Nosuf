package com.example.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class HudEditScreen extends Screen {
    private FriendSyncManager.HudElementConfig draggingElement = null;
    private double dragOffsetX;
    private double dragOffsetY;

    public HudEditScreen() {
        super(Component.literal("Nosuf HUD Editor"));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        // Лёгкое затемнение экрана для удобного позиционирования
        g.fill(0, 0, this.width, this.height, 0x55000000);

        int accent = ClickGuiScreen.getCurrentAccentColor();

        // Верхняя плашка с подсказкой и кнопкой "Назад в GUI"
        String hint = "ЛКМ — перетащить | Колёсико — размер | ESC — сохранить";
        int hintW = this.font.width(hint) + 16;
        int hx = (this.width - hintW) / 2;
        g.fill(hx, 8, hx + hintW, 24, 0xDD111116);
        drawOutline(g, hx, 8, hintW, 16, accent);
        g.text(this.font, Component.literal(hint), hx + 8, 12, 0xFFFFFFFF, false);

        // Рисуем демо-превью всех HUD элементов и рамки выделения
        for (FriendSyncManager.HudElementConfig el : FriendSyncManager.HUD_ELEMENTS.values()) {
            float w = el.baseWidth * el.scale;
            float h = el.baseHeight * el.scale;

            el.x = Math.max(2, Math.min(this.width - w - 2, el.x));
            el.y = Math.max(2, Math.min(this.height - h - 2, el.y));

            boolean hovered = mouseX >= el.x && mouseX <= el.x + w && mouseY >= el.y && mouseY <= el.y + h;
            boolean active = (draggingElement == el) || hovered;

            HudRenderer.renderElementPreview(g, this.font, el);

            int boxColor = active ? accent : 0x88FFFFFF;
            drawOutline(g, (int) el.x - 1, (int) el.y - 1, (int) w + 2, (int) h + 2, boxColor);

            String tag = el.label + String.format(" (%.1fx)", el.scale);
            int labelY = (el.y > 14) ? ((int) el.y - 10) : ((int) (el.y + h + 3));
            g.text(this.font, Component.literal(tag), (int) el.x, labelY, active ? accent : 0xFFD4D4D8, false);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            double mx = event.x();
            double my = event.y();
            for (FriendSyncManager.HudElementConfig el : FriendSyncManager.HUD_ELEMENTS.values()) {
                float w = el.baseWidth * el.scale;
                float h = el.baseHeight * el.scale;
                if (mx >= el.x && mx <= el.x + w && my >= el.y && my <= el.y + h) {
                    draggingElement = el;
                    dragOffsetX = mx - el.x;
                    dragOffsetY = my - el.y;
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (draggingElement != null && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            draggingElement.x = (float) (event.x() - dragOffsetX);
            draggingElement.y = (float) (event.y() - dragOffsetY);
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            draggingElement = null;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        for (FriendSyncManager.HudElementConfig el : FriendSyncManager.HUD_ELEMENTS.values()) {
            float w = el.baseWidth * el.scale;
            float h = el.baseHeight * el.scale;
            if (mouseX >= el.x && mouseX <= el.x + w && mouseY >= el.y && mouseY <= el.y + h) {
                float delta = (scrollY > 0) ? 0.1f : -0.1f;
                el.scale = Math.max(0.5f, Math.min(2.2f, Math.round((el.scale + delta) * 10f) / 10f));
                return true;
            }
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_ESCAPE) {
            Minecraft.getInstance().gui.setScreen(new ClickGuiScreen());
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void drawOutline(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }
}
