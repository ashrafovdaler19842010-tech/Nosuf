package com.example.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.ArrayList;
import java.util.List;

public class ClickGuiScreen extends Screen {

private static float savedX = -1;
private static float savedY = -1;
private static float scale = 1.0f;
private static int themeIndex = 0;
private static int fontStyleIndex = 0;
private static boolean guiSoundEnabled = true;
private static int guiSoundIndex = 0;

private static Category selectedCategory = Category.COMBAT;
private static final List<VisualModule> MODULES = new ArrayList<>();

static {
    MODULES.add(new VisualModule("TargetHUD", "Отображает здоровье и броню цели в бою", Category.COMBAT, true));
    MODULES.add(new VisualModule("PlayerESP", "Красивая обводка и подсветка игроков", Category.RENDER, false));
    MODULES.add(new VisualModule("Sprint", "Автоматический бег при движении вперёд", Category.MOVEMENT, true));
    MODULES.add(new VisualModule("Watermark", "Отображает логотип клиента и FPS в углу", Category.HUD, true));
}

private static final Theme[] THEMES = {
    new Theme("Красный",    0xFFFF4D4D, 0x33FF4D4D, 0xEC131316, 0xF40E0E11),
    new Theme("Оранжевый",  0xFFFF8C24, 0x33FF8C24, 0xEC161311, 0xF4110E0C),
    new Theme("Синий",      0xFF3B82F6, 0x333B82F6, 0xEC11141B, 0xF40C0F14),
    new Theme("Белый",      0xFFF4F4F5, 0x26FFFFFF, 0xEC151517, 0xF4101012),
    new Theme("Изумрудный", 0xFF10B981, 0x3310B981, 0xEC111715, 0xF40C1210),
    new Theme("Фиолетовый", 0xFFA855F7, 0x33A855F7, 0xEC16121B, 0xF4110D15),
    new Theme("Розовый",    0xFFEC4899, 0x33EC4899, 0xEC181216, 0xF4130D11),
    new Theme("Золотой",    0xFFEAB308, 0x33EAB308, 0xEC171510, 0xF412100B),
    new Theme("Мятный",     0xFF06B6D4, 0x3306B6D4, 0xEC101618, 0xF40B1113),
    new Theme("Бордовый",   0xFFE11D48, 0x33E11D48, 0xEC181113, 0xF4130C0E)
};

private static final FontPreset[] FONT_PRESETS = {
    new FontPreset("Smooth", 0.92f, false, false),
    new FontPreset("Bold",   0.95f, true,  false),
    new FontPreset("Compact",0.82f, false, false),
    new FontPreset("Classic",1.00f, false, true)
};

private static final SoundPreset[] SOUND_PRESETS = {
    new SoundPreset("Click",    SoundEvents.UI_BUTTON_CLICK.value(), 1.15f),
    new SoundPreset("Pop",      SoundEvents.ITEM_PICKUP,             1.40f),
    new SoundPreset("Orb",      SoundEvents.EXPERIENCE_ORB_PICKUP,   1.20f),
    new SoundPreset("Pling",    SoundEvents.NOTE_BLOCK_PLING.value(),1.35f),
    new SoundPreset("Amethyst", SoundEvents.AMETHYST_BLOCK_CHIME,    1.25f)
};

private static final int BASE_WIDTH = 445;
private static final int BASE_HEIGHT = 275;
private static final int SIDEBAR_WIDTH = 115;

private float guiX;
private float guiY;
private boolean dragging = false;
private double dragOffsetX;
private double dragOffsetY;

private String searchQuery = "";
private boolean searchFocused = false;
private long openTimeMs;

public ClickGuiScreen() {
    super(Component.literal("Nosuf ClickGUI"));
}

@Override
protected void init() {
    super.init();
    this.openTimeMs = System.currentTimeMillis();

    if (savedX < 0 || savedY < 0) {
        savedX = (this.width - BASE_WIDTH * scale) / 2f;
        savedY = (this.height - BASE_HEIGHT * scale) / 2f;
    }
    clampPosition();
    this.guiX = savedX;
    this.guiY = savedY;
}

private void playGuiSound() {
    if (!guiSoundEnabled) return;
    SoundPreset preset = SOUND_PRESETS[guiSoundIndex];
    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(preset.event, preset.pitch, 0.45f));
}

private void clampPosition() {
    float scaledW = BASE_WIDTH * scale;
    float scaledH = BASE_HEIGHT * scale;
    savedX = Math.max(8, Math.min(this.width - scaledW - 8, savedX));
    savedY = Math.max(8, Math.min(this.height - scaledH - 8, savedY));
}

private boolean isMirrored() {
    float centerX = guiX + (BASE_WIDTH * scale) / 2f;
    return centerX > (this.width / 2f);
}

private float getAnimationProgress() {
    float elapsed = (System.currentTimeMillis() - openTimeMs) / 260.0f;
    float t = Math.max(0f, Math.min(1f, elapsed));
    return 1f - (float) Math.pow(1f - t, 3);
}

private float getAnimatedY() {
    float progress = getAnimationProgress();
    float startY = this.height + 20f;
    return startY + (guiY - startY) * progress;
}

private void drawStyledText(GuiGraphicsExtractor g, String text, float x, float y, int color) {
    FontPreset fp = FONT_PRESETS[fontStyleIndex];
    Component comp = Component.literal(text).withStyle(Style.EMPTY.withBold(fp.bold));

    g.pose().pushMatrix();
    g.pose().translate(x, y);
    g.pose().scale(fp.scale, fp.scale);
    g.text(this.font, comp, 0, 0, color, fp.shadow);
    g.pose().popMatrix();
}
@Override
public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    double mouseX = event.x();
    double mouseY = event.y();
    float animY = getAnimatedY();
    double lx = (mouseX - guiX) / scale;
    double ly = (mouseY - animY) / scale;

    if (!isInside(lx, ly, 0, 0, BASE_WIDTH, BASE_HEIGHT)) {
        searchFocused = false;
        return super.mouseClicked(event, doubleClick);
    }

    if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
        this.dragging = true;
        this.dragOffsetX = mouseX - guiX;
        this.dragOffsetY = mouseY - guiY;
        return true;
    }

    if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
        return super.mouseClicked(event, doubleClick);
    }

    boolean mirrored = isMirrored();
    int sidebarX = mirrored ? (BASE_WIDTH - SIDEBAR_WIDTH) : 0;
    int contentX = mirrored ? 0 : SIDEBAR_WIDTH;
    int contentW = BASE_WIDTH - SIDEBAR_WIDTH;

    int catY = 48;
    for (Category cat : Category.values()) {
        int itemY = (cat == Category.SETTINGS) ? (BASE_HEIGHT - 32) : catY;
        if (isInside(lx, ly, sidebarX + 8, itemY - 4, SIDEBAR_WIDTH - 16, 22)) {
            if (selectedCategory != cat) {
                selectedCategory = cat;
                searchQuery = "";
                searchFocused = false;
                playGuiSound();
            }
            return true;
        }
        if (cat != Category.SETTINGS) {
            catY += 28;
        }
    }

    int topY = 10;
    int searchW = contentW - 20;
    int searchX = contentX + 10;

    if (selectedCategory != Category.SETTINGS) {
        if (isInside(lx, ly, searchX, topY, searchW, 20)) {
            searchFocused = true;
            playGuiSound();
            return true;
        } else {
            searchFocused = false;
        }

        int modY = 48;
        for (VisualModule mod : MODULES) {
            boolean matchesSearch = !searchQuery.isEmpty() && mod.name.toLowerCase().contains(searchQuery.toLowerCase());
            if (searchQuery.isEmpty() && mod.category != selectedCategory) continue;
            if (!searchQuery.isEmpty() && !matchesSearch) continue;

            int cardX = contentX + 10;
            int cardW = contentW - 20;
            if (isInside(lx, ly, cardX, modY, cardW, 38)) {
                mod.enabled = !mod.enabled;
                playGuiSound();
                return true;
            }
            modY += 44;
        }
    } else {
        int cardX = contentX + 10;
        int cardW = contentW - 20;

        int fontY = 48;
        int btnW = (cardW - 20 - 12) / 4;
        for (int i = 0; i < FONT_PRESETS.length; i++) {
            int bx = cardX + 10 + i * (btnW + 4);
            if (isInside(lx, ly, bx, fontY + 20, btnW, 18)) {
                fontStyleIndex = i;
                playGuiSound();
                return true;
            }
        }

        int themeY = 98;
        int swatchW = (cardW - 20 - 16) / 5;
        for (int i = 0; i < THEMES.length; i++) {
            int row = i / 5;
            int col = i % 5;
            int sx = cardX + 10 + col * (swatchW + 4);
            int sy = themeY + 20 + row * 22;
            if (isInside(lx, ly, sx, sy, swatchW, 18)) {
                themeIndex = i;
                playGuiSound();
                return true;
            }
        }

        int scaleY = 172;
        if (isInside(lx, ly, cardX + cardW - 76, scaleY + 7, 20, 18)) {
            scale = Math.max(0.7f, Math.round((scale - 0.1f) * 10f) / 10f);
            clampPosition();
            guiX = savedX;
            guiY = savedY;
            playGuiSound();
            return true;
        }
        if (isInside(lx, ly, cardX + cardW - 30, scaleY + 7, 20, 18)) {
            scale = Math.min(1.5f, Math.round((scale + 0.1f) * 10f) / 10f);
            clampPosition();
            guiX = savedX;
            guiY = savedY;
            playGuiSound();
            return true;
        }

        int soundY = 212;
        if (isInside(lx, ly, cardX + cardW - 46, soundY + 6, 36, 16)) {
            guiSoundEnabled = !guiSoundEnabled;
            playGuiSound();
            return true;
        }
        int sBtnW = (cardW - 20 - 16) / 5;
        for (int i = 0; i < SOUND_PRESETS.length; i++) {
            int sbx = cardX + 10 + i * (sBtnW + 4);
            if (isInside(lx, ly, sbx, soundY + 27, sBtnW, 17)) {
                guiSoundIndex = i;
                guiSoundEnabled = true;
                playGuiSound();
                return true;
            }
        }
    }

       return true;
}

@Override
public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
    if (this.dragging && event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
        savedX = (float) (event.x() - dragOffsetX);
        savedY = (float) (event.y() - dragOffsetY);
        clampPosition();
        this.guiX = savedX;
        this.guiY = savedY;
        return true;
    }
    return super.mouseDragged(event, dragX, dragY);
}

@Override
public boolean mouseReleased(MouseButtonEvent event) {
    if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
        this.dragging = false;
    }
    return super.mouseReleased(event);
}

@Override
public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {

    Theme theme = THEMES[themeIndex];
    float animY = getAnimatedY();
    boolean mirrored = isMirrored();

    double localMouseX = (mouseX - guiX) / scale;
    double localMouseY = (mouseY - animY) / scale;

    g.pose().pushMatrix();
    g.pose().translate(guiX, animY);
    g.pose().scale(scale, scale);

    drawSmoothRoundedRect(g, 0, 0, BASE_WIDTH, BASE_HEIGHT, 9, theme.bgMain);
    drawSmoothRoundedOutline(g, 0, 0, BASE_WIDTH, BASE_HEIGHT, 9, 0x33FFFFFF);

    int sidebarX = mirrored ? (BASE_WIDTH - SIDEBAR_WIDTH) : 0;
    int contentX = mirrored ? 0 : SIDEBAR_WIDTH;
    int contentW = BASE_WIDTH - SIDEBAR_WIDTH;

    drawSmoothSidebar(g, sidebarX, 0, SIDEBAR_WIDTH, BASE_HEIGHT, 9, theme.bgSidebar, mirrored);

    int dividerX = mirrored ? contentW : SIDEBAR_WIDTH;
    g.fill(dividerX, 0, dividerX + 1, BASE_HEIGHT, 0x1FFFFFFF);

    drawStyledText(g, "✦", sidebarX + 14, 16, theme.accent);
    drawStyledText(g, "Nosuf", sidebarX + 26, 16, 0xFFFFFFFF);

    int catY = 48;
    for (Category cat : Category.values()) {
        boolean isSettings = (cat == Category.SETTINGS);
        int itemY = isSettings ? (BASE_HEIGHT - 32) : catY;

        if (isSettings) {
            g.fill(sidebarX + 10, itemY - 10, sidebarX + SIDEBAR_WIDTH - 10, itemY - 9, 0x1FFFFFFF);
        }

        boolean active = (cat == selectedCategory);
        boolean hovered = isInside(localMouseX, localMouseY, sidebarX + 8, itemY - 4, SIDEBAR_WIDTH - 16, 22);

        if (active) {
            drawSmoothRoundedRect(g, sidebarX + 8, itemY - 4, SIDEBAR_WIDTH - 16, 22, 6, theme.accentSoft);
            int indicatorX = mirrored ? (sidebarX + SIDEBAR_WIDTH - 11) : (sidebarX + 8);
            g.fill(indicatorX, itemY - 1, indicatorX + 2, itemY + 15, theme.accent);
        } else if (hovered) {
            drawSmoothRoundedRect(g, sidebarX + 8, itemY - 4, SIDEBAR_WIDTH - 16, 22, 6, 0x16FFFFFF);
        }

        int textColor = active ? theme.accent : (hovered ? 0xFFE4E4E7 : 0xFF9CA3AF);
        drawStyledText(g, cat.title, sidebarX + 18, itemY + 3, textColor);

        if (!isSettings) {
            catY += 28;
        }
    }

    int topY = 10;
    int searchW = contentW - 20;
    int searchX = contentX + 10;

    if (selectedCategory != Category.SETTINGS) {
        drawSmoothRoundedRect(g, searchX, topY, searchW, 20, 6, 0xFF1A1A1E);
        if (searchFocused) {
            drawSmoothRoundedOutline(g, searchX, topY, searchW, 20, 6, theme.accent);
        }
        String displaySearch = searchQuery.isEmpty() && !searchFocused ? "Search..." : searchQuery + (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
        int searchTextColor = searchQuery.isEmpty() && !searchFocused ? 0xFF71717A : 0xFFFFFFFF;
        drawStyledText(g, displaySearch, searchX + 8, topY + 6, searchTextColor);

        g.fill(contentX, 38, contentX + contentW, 39, 0x1FFFFFFF);

        int modY = 48;
        for (VisualModule mod : MODULES) {
            boolean matchesSearch = !searchQuery.isEmpty() && mod.name.toLowerCase().contains(searchQuery.toLowerCase());
            if (searchQuery.isEmpty() && mod.category != selectedCategory) continue;
            if (!searchQuery.isEmpty() && !matchesSearch) continue;

            int cardX = contentX + 10;
            int cardW = contentW - 20;
            int cardH = 38;
            boolean modHovered = isInside(localMouseX, localMouseY, cardX, modY, cardW, cardH);

            int cardBg = mod.enabled ? 0xFF1D1D22 : (modHovered ? 0xFF1A1A1F : 0xFF16161A);
            drawSmoothRoundedRect(g, cardX, modY, cardW, cardH, 7, cardBg);
            if (mod.enabled) {
                drawSmoothRoundedOutline(g, cardX, modY, cardW, cardH, 7, theme.accentSoft);
            }

            String diamond = mod.enabled ? "✦ " : "✧ ";
            int titleColor = mod.enabled ? theme.accent : 0xFFA1A1AA;
            drawStyledText(g, diamond + mod.name, cardX + 10, modY + 8, titleColor);
            drawStyledText(g, mod.description, cardX + 10, modY + 21, 0xFF9CA3AF);

            modY += 44;
        }
    } else {
        drawStyledText(g, "Settings", contentX + 12, topY + 6, 0xFFFFFFFF);
        g.fill(contentX, 38, contentX + contentW, 39, 0x1FFFFFFF);

        int cardX = contentX + 10;
        int cardW = contentW - 20;

        int fontY = 48;
        drawSmoothRoundedRect(g, cardX, fontY, cardW, 44, 7, 0xFF16161A);
        drawStyledText(g, "Шрифт интерфейса", cardX + 10, fontY + 7, 0xFFE4E4E7);
        int btnW = (cardW - 20 - 12) / 4;
        for (int i = 0; i < FONT_PRESETS.length; i++) {
            int bx = cardX + 10 + i * (btnW + 4);
            boolean sel = (i == fontStyleIndex);
            boolean hov = isInside(localMouseX, localMouseY, bx, fontY + 20, btnW, 18);
            drawSmoothRoundedRect(g, bx, fontY + 20, btnW, 18, 5, sel ? theme.accentSoft : (hov ? 0xFF24242A : 0xFF1D1D22));
            if (sel) drawSmoothRoundedOutline(g, bx, fontY + 20, btnW, 18, 5, theme.accent);
            drawStyledText(g, FONT_PRESETS[i].name, bx + 6, fontY + 25, sel ? theme.accent : 0xFFA1A1AA);
        }

        int themeY = 98;
        drawSmoothRoundedRect(g, cardX, themeY, cardW, 68, 7, 0xFF16161A);
        drawStyledText(g, "Цветовая тема: " + theme.name, cardX + 10, themeY + 7, 0xFFE4E4E7);
        int swatchW = (cardW - 20 - 16) / 5;
        for (int i = 0; i < THEMES.length; i++) {
            int row = i / 5;
            int col = i % 5;
            int sx = cardX + 10 + col * (swatchW + 4);
            int sy = themeY + 20 + row * 22;
            Theme t = THEMES[i];
            boolean sel = (i == themeIndex);
            drawSmoothRoundedRect(g, sx, sy, swatchW, 18, 5, sel ? t.accentSoft : 0xFF1D1D22);
            if (sel) drawSmoothRoundedOutline(g, sx, sy, swatchW, 18, 5, t.accent);
            drawSmoothRoundedRect(g, sx + 5, sy + 5, 8, 8, 3, t.accent);
            drawStyledText(g, t.name.substring(0, Math.min(4, t.name.length())), sx + 16, sy + 5, sel ? 0xFFFFFFFF : 0xFFA1A1AA);
        }

        int scaleY = 172;
        drawSmoothRoundedRect(g, cardX, scaleY, cardW, 32, 7, 0xFF16161A);
        drawStyledText(g, "Масштаб меню", cardX + 10, scaleY + 12, 0xFFE4E4E7);
        drawSmoothRoundedRect(g, cardX + cardW - 76, scaleY + 7, 20, 18, 5, 0xFF222228);
        drawStyledText(g, "-", cardX + cardW - 69, scaleY + 12, 0xFFFFFFFF);
        drawStyledText(g, String.format("%.1fx", scale), cardX + cardW - 52, scaleY + 12, theme.accent);
        drawSmoothRoundedRect(g, cardX + cardW - 30, scaleY + 7, 20, 18, 5, 0xFF222228);
        drawStyledText(g, "+", cardX + cardW - 23, scaleY + 12, 0xFFFFFFFF);

        int soundY = 212;
        drawSmoothRoundedRect(g, cardX, soundY, cardW, 50, 7, 0xFF16161A);
        drawStyledText(g, "GUI Sound", cardX + 10, soundY + 9, 0xFFE4E4E7);

        drawSmoothRoundedRect(g, cardX + cardW - 46, soundY + 6, 36, 16, 8, guiSoundEnabled ? theme.accentSoft : 0xFF222228);
        int knobX = guiSoundEnabled ? (cardX + cardW - 24) : (cardX + cardW - 44);
        drawSmoothRoundedRect(g, knobX, soundY + 8, 12, 12, 6, guiSoundEnabled ? theme.accent : 0xFF71717A);

        int sBtnW = (cardW - 20 - 16) / 5;
        for (int i = 0; i < SOUND_PRESETS.length; i++) {
            int sbx = cardX + 10 + i * (sBtnW + 4);
            boolean sel = guiSoundEnabled && (i == guiSoundIndex);
            drawSmoothRoundedRect(g, sbx, soundY + 27, sBtnW, 17, 5, sel ? theme.accentSoft : 0xFF1D1D22);
            if (sel) drawSmoothRoundedOutline(g, sbx, soundY + 27, sBtnW, 17, 5, theme.accent);
            drawStyledText(g, SOUND_PRESETS[i].name, sbx + 5, soundY + 31, sel ? theme.accent : 0xFFA1A1AA);
        }
    }

    g.pose().popMatrix();
}
@Override
public boolean charTyped(CharacterEvent event) {
    if (searchFocused && event.codepoint() >= 32) {
        searchQuery += Character.toString(event.codepoint());
        return true;
    }
    return super.charTyped(event);
}

@Override
public boolean keyPressed(KeyEvent event) {
    if (searchFocused) {
        if (event.key() == InputConstants.KEY_BACKSPACE && !searchQuery.isEmpty()) {
            searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
            return true;
        }
        if (event.key() == InputConstants.KEY_ESCAPE || event.key() == InputConstants.KEY_RETURN) {
            searchFocused = false;
            return true;
        }
    }
    return super.keyPressed(event);
}

@Override
public boolean isPauseScreen() {
    return false;
}

private boolean isInside(double mx, double my, int x, int y, int w, int h) {
    return mx >= x && mx <= x + w && my >= y && my <= y + h;
}

private int withAlpha(int color, float alphaFactor) {
    int a = (color >>> 24) & 0xFF;
    int newA = Math.max(0, Math.min(255, Math.round(a * alphaFactor)));
    return (newA << 24) | (color & 0x00FFFFFF);
}

private void drawSmoothCorner(GuiGraphicsExtractor g, int cornerX, int cornerY, int r, int quadX, int quadY, int color) {
    for (int py = 0; py < r; py++) {
        for (int px = 0; px < r; px++) {
            float dx = (quadX < 0 ? (r - px - 0.5f) : (px + 0.5f));
            float dy = (quadY < 0 ? (r - py - 0.5f) : (py + 0.5f));
            double dist = Math.sqrt(dx * dx + dy * dy);
            float coverage = (float) Math.max(0.0, Math.min(1.0, r + 0.5 - dist));
            if (coverage > 0.02f) {
                g.fill(cornerX + px, cornerY + py, cornerX + px + 1, cornerY + py + 1, withAlpha(color, coverage));
            }
        }
    }
}

private void drawSmoothRoundedRect(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
    r = Math.min(r, Math.min(w / 2, h / 2));
    if (r <= 0) {
        g.fill(x, y, x + w, y + h, color);
        return;
    }
    g.fill(x + r, y, x + w - r, y + h, color);
    g.fill(x, y + r, x + r, y + h - r, color);
    g.fill(x + w - r, y + r, x + w, y + h - r, color);

    drawSmoothCorner(g, x, y, r, -1, -1, color);
    drawSmoothCorner(g, x + w - r, y, r, 1, -1, color);
    drawSmoothCorner(g, x, y + h - r, r, -1, 1, color);
    drawSmoothCorner(g, x + w - r, y + h - r, r, 1, 1, color);
}

private void drawSmoothSidebar(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color, boolean roundRight) {
    if (!roundRight) {
        g.fill(x + r, y, x + w, y + h, color);
        g.fill(x, y + r, x + r, y + h - r, color);
        drawSmoothCorner(g, x, y, r, -1, -1, color);
        drawSmoothCorner(g, x, y + h - r, r, -1, 1, color);
    } else {
        g.fill(x, y, x + w - r, y + h, color);
        g.fill(x + w - r, y + r, x + w, y + h - r, color);
        drawSmoothCorner(g, x + w - r, y, r, 1, -1, color);
        drawSmoothCorner(g, x + w - r, y + h - r, r, 1, 1, color);
    }
}

private void drawSmoothRoundedOutline(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
    g.fill(x + r, y, x + w - r, y + 1, color);
    g.fill(x + r, y + h - 1, x + w - r, y + h, color);
    g.fill(x, y + r, x + 1, y + h - r, color);
    g.fill(x + w - 1, y + r, x + w, y + h - r, color);
}

public enum Category {
    COMBAT("Combat"),
    MOVEMENT("Movement"),
    RENDER("Render"),
    HUD("Hud"),
    SETTINGS("Settings");

    final String title;
    Category(String title) { this.title = title; }
}

public static class VisualModule {
    public final String name;
    public final String description;
    public final Category category;
    public boolean enabled;

    public VisualModule(String name, String description, Category category, boolean enabled) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.enabled = enabled;
    }
}

private record Theme(String name, int accent, int accentSoft, int bgMain, int bgSidebar) {}
private record FontPreset(String name, float scale, boolean bold, boolean shadow) {}
private record SoundPreset(String name, SoundEvent event, float pitch) {}
}
