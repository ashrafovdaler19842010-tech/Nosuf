package com.example.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class ClickGuiScreen extends Screen {

private static float savedX = -1;
private static float savedY = -1;
private static float scale = 1.0f;
private static int themeIndex = 0;
private static Category selectedCategory = Category.COMBAT;
private static final List<VisualModule> MODULES = new ArrayList<>();

static {
    MODULES.add(new VisualModule("TargetHUD", "Отображает здоровье и броню цели в бою", Category.COMBAT, true));
    MODULES.add(new VisualModule("PlayerESP", "Красивая обводка и подсветка игроков", Category.RENDER, false));
    MODULES.add(new VisualModule("Sprint", "Автоматический бег при движении вперёд", Category.MOVEMENT, true));
    MODULES.add(new VisualModule("Watermark", "Отображает логотип клиента и FPS в углу", Category.HUD, true));
}

private static final Theme[] THEMES = {
    new Theme("Красный",    0xFFFF4D4D, 0x33FF4D4D, 0xE6141417, 0xF00F0F12),
    new Theme("Оранжевый",  0xFFFF8C24, 0x33FF8C24, 0xE6161311, 0xF0110E0C),
    new Theme("Синий",      0xFF3B82F6, 0x333B82F6, 0xE611141B, 0xF00C0F14),
    new Theme("Белый",      0xFFF4F4F5, 0x26FFFFFF, 0xE6151517, 0xF0101012),
    new Theme("Изумрудный", 0xFF10B981, 0x3310B981, 0xE6111715, 0xF00C1210),
    new Theme("Фиолетовый", 0xFFA855F7, 0x33A855F7, 0xE616121B, 0xF0110D15),
    new Theme("Розовый",    0xFFEC4899, 0x33EC4899, 0xE6181216, 0xF0130D11),
    new Theme("Золотой",    0xFFEAB308, 0x33EAB308, 0xE6171510, 0xF012100B),
    new Theme("Мятный",     0xFF06B6D4, 0x3306B6D4, 0xE6101618, 0xF00B1113),
    new Theme("Бордовый",   0xFFE11D48, 0x33E11D48, 0xE6181113, 0xF0130C0E)
};

private static final int BASE_WIDTH = 440;
private static final int BASE_HEIGHT = 270;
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
    float elapsed = (System.currentTimeMillis() - openTimeMs) / 280.0f;
    float t = Math.max(0f, Math.min(1f, elapsed));
    return 1f - (float) Math.pow(1f - t, 3);
}

private float getAnimatedY() {
    float progress = getAnimationProgress();
    float startY = this.height + 20f;
    return startY + (guiY - startY) * progress;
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

    drawRoundedRect(g, 0, 0, BASE_WIDTH, BASE_HEIGHT, 8, theme.bgMain);
    drawRoundedOutline(g, 0, 0, BASE_WIDTH, BASE_HEIGHT, 8, 0x33FFFFFF);

    int sidebarX = mirrored ? (BASE_WIDTH - SIDEBAR_WIDTH) : 0;
    int contentX = mirrored ? 0 : SIDEBAR_WIDTH;
    int contentW = BASE_WIDTH - SIDEBAR_WIDTH;

    drawSidebarBackground(g, sidebarX, 0, SIDEBAR_WIDTH, BASE_HEIGHT, 8, theme.bgSidebar, mirrored);

    int dividerX = mirrored ? contentW : SIDEBAR_WIDTH;
    g.fill(dividerX, 0, dividerX + 1, BASE_HEIGHT, 0x1FFFFFFF);

    g.text(this.font, "✦", sidebarX + 14, 16, theme.accent, false);
    g.text(this.font, "Nosuf", sidebarX + 26, 16, 0xFFFFFFFF, false);

    int catY = 48;
    for (Category cat : Category.values()) {
        boolean active = (cat == selectedCategory);
        boolean hovered = isInside(localMouseX, localMouseY, sidebarX + 8, catY - 4, SIDEBAR_WIDTH - 16, 22);

        if (active) {
            drawRoundedRect(g, sidebarX + 8, catY - 4, SIDEBAR_WIDTH - 16, 22, 5, theme.accentSoft);
            int indicatorX = mirrored ? (sidebarX + SIDEBAR_WIDTH - 11) : (sidebarX + 8);
            g.fill(indicatorX, catY - 1, indicatorX + 2, catY + 15, theme.accent);
        } else if (hovered) {
            drawRoundedRect(g, sidebarX + 8, catY - 4, SIDEBAR_WIDTH - 16, 22, 5, 0x14FFFFFF);
        }

        int textColor = active ? theme.accent : (hovered ? 0xFFE4E4E7 : 0xFF9CA3AF);
        g.text(this.font, cat.title, sidebarX + 18, catY + 3, textColor, false);
        catY += 28;
    }

    int topY = 10;
    int scaleBoxW = 62;
    int themeBoxW = 74;
    int searchW = contentW - scaleBoxW - themeBoxW - 28;
    int searchX = contentX + 10;
    int themeX = searchX + searchW + 6;
    int scaleX = themeX + themeBoxW + 6;

    drawRoundedRect(g, searchX, topY, searchW, 20, 5, 0xFF1A1A1E);
    if (searchFocused) {
        drawRoundedOutline(g, searchX, topY, searchW, 20, 5, theme.accent);
    }
    String displaySearch = searchQuery.isEmpty() && !searchFocused ? "Search..." : searchQuery + (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
    int searchTextColor = searchQuery.isEmpty() && !searchFocused ? 0xFF71717A : 0xFFFFFFFF;
    g.text(this.font, displaySearch, searchX + 8, topY + 6, searchTextColor, false);

    boolean themeHovered = isInside(localMouseX, localMouseY, themeX, topY, themeBoxW, 20);
    drawRoundedRect(g, themeX, topY, themeBoxW, 20, 5, themeHovered ? 0xFF27272D : 0xFF1A1A1E);
    drawRoundedRect(g, themeX + 6, topY + 6, 8, 8, 3, theme.accent);
    g.text(this.font, theme.name, themeX + 18, topY + 6, 0xFFE4E4E7, false);

    drawRoundedRect(g, scaleX, topY, scaleBoxW, 20, 5, 0xFF1A1A1E);
    g.text(this.font, "-", scaleX + 6, topY + 6, 0xFFA1A1AA, false);
    String scaleText = String.format("%.1fx", scale);
    g.text(this.font, scaleText, scaleX + 19, topY + 6, 0xFFFFFFFF, false);
    g.text(this.font, "+", scaleX + scaleBoxW - 11, topY + 6, 0xFFA1A1AA, false);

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
        drawRoundedRect(g, cardX, modY, cardW, cardH, 6, cardBg);
        if (mod.enabled) {
            drawRoundedOutline(g, cardX, modY, cardW, cardH, 6, theme.accentSoft);
        }

        String diamond = mod.enabled ? "✦ " : "✧ ";
        int titleColor = mod.enabled ? theme.accent : 0xFFA1A1AA;
        g.text(this.font, diamond + mod.name, cardX + 10, modY + 8, titleColor, false);
        g.text(this.font, mod.description, cardX + 10, modY + 21, 0xFF9CA3AF, false);

        modY += 44;
    }

    g.pose().popMatrix();
}
@Override
public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
    if (event.button() != 0) return super.mouseClicked(event, doubleClick);

    float animY = getAnimatedY();
    double lx = (event.x() - guiX) / scale;
    double ly = (event.y() - animY) / scale;

    if (!isInside(lx, ly, 0, 0, BASE_WIDTH, BASE_HEIGHT)) {
        searchFocused = false;
        return super.mouseClicked(event, doubleClick);
    }

    boolean mirrored = isMirrored();
    int sidebarX = mirrored ? (BASE_WIDTH - SIDEBAR_WIDTH) : 0;
    int contentX = mirrored ? 0 : SIDEBAR_WIDTH;
    int contentW = BASE_WIDTH - SIDEBAR_WIDTH;

    int catY = 48;
    for (Category cat : Category.values()) {
        if (isInside(lx, ly, sidebarX + 8, catY - 4, SIDEBAR_WIDTH - 16, 22)) {
            selectedCategory = cat;
            searchQuery = "";
            searchFocused = false;
            return true;
        }
        catY += 28;
    }

    int topY = 10;
    int scaleBoxW = 62;
    int themeBoxW = 74;
    int searchW = contentW - scaleBoxW - themeBoxW - 28;
    int searchX = contentX + 10;
    int themeX = searchX + searchW + 6;
    int scaleX = themeX + themeBoxW + 6;

    if (isInside(lx, ly, searchX, topY, searchW, 20)) {
        searchFocused = true;
        return true;
    } else {
        searchFocused = false;
    }

    if (isInside(lx, ly, themeX, topY, themeBoxW, 20)) {
        themeIndex = (themeIndex + 1) % THEMES.length;
        return true;
    }

    if (isInside(lx, ly, scaleX, topY, 18, 20)) {
        scale = Math.max(0.7f, Math.round((scale - 0.1f) * 10f) / 10f);
        clampPosition();
        guiX = savedX;
        guiY = savedY;
        return true;
    }
    if (isInside(lx, ly, scaleX + scaleBoxW - 18, topY, 18, 20)) {
        scale = Math.min(1.5f, Math.round((scale + 0.1f) * 10f) / 10f);
        clampPosition();
        guiX = savedX;
        guiY = savedY;
        return true;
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
            return true;
        }
        modY += 44;
    }

    this.dragging = true;
    this.dragOffsetX = event.x() - guiX;
    this.dragOffsetY = event.y() - guiY;
    return true;
}

@Override
public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
    if (this.dragging && event.button() == 0) {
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
    if (event.button() == 0) {
        this.dragging = false;
    }
    return super.mouseReleased(event);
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

private void drawRoundedRect(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
    r = Math.min(r, Math.min(w / 2, h / 2));
    g.fill(x + r, y, x + w - r, y + h, color);
    g.fill(x, y + r, x + r, y + h - r, color);
    g.fill(x + w - r, y + r, x + w, y + h - r, color);

    for (int dy = 0; dy < r; dy++) {
        int dx = (int) Math.round(r - Math.sqrt(r * r - (r - dy) * (r - dy)));
        g.fill(x + dx, y + dy, x + r, y + dy + 1, color);
        g.fill(x + w - r, y + dy, x + w - dx, y + dy + 1, color);
        g.fill(x + dx, y + h - dy - 1, x + r, y + h - dy, color);
        g.fill(x + w - r, y + h - dy - 1, x + w - dx, y + h - dy, color);
    }
}

private void drawSidebarBackground(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color, boolean roundRight) {
    if (!roundRight) {
        g.fill(x + r, y, x + w, y + h, color);
        g.fill(x, y + r, x + r, y + h - r, color);
        for (int dy = 0; dy < r; dy++) {
            int dx = (int) Math.round(r - Math.sqrt(r * r - (r - dy) * (r - dy)));
            g.fill(x + dx, y + dy, x + r, y + dy + 1, color);
            g.fill(x + dx, y + h - dy - 1, x + r, y + h - dy, color);
        }
    } else {
        g.fill(x, y, x + w - r, y + h, color);
        g.fill(x + w - r, y + r, x + w, y + h - r, color);
        for (int dy = 0; dy < r; dy++) {
            int dx = (int) Math.round(r - Math.sqrt(r * r - (r - dy) * (r - dy)));
            g.fill(x + w - r, y + dy, x + w - dx, y + dy + 1, color);
            g.fill(x + w - r, y + h - dy - 1, x + w - dx, y + h - dy, color);
        }
    }
}

private void drawRoundedOutline(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
    g.fill(x + r, y, x + w - r, y + 1, color);
    g.fill(x + r, y + h - 1, x + w - r, y + h, color);
    g.fill(x, y + r, x + 1, y + h - r, color);
    g.fill(x + w - 1, y + r, x + w, y + h - r, color);
}

public enum Category {
    COMBAT("Combat"),
    MOVEMENT("Movement"),
    RENDER("Render"),
    HUD("Hud");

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
}
