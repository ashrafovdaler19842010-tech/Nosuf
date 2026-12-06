package com.example.client;

import com.example.client.modules.AimBot;
import com.example.client.modules.ConditionChecker;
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
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.core.registries.BuiltInRegistries;

import java.util.ArrayList;
import java.util.List;

public class ClickGuiScreen extends Screen {

    private static float savedX = -1;
    private static float savedY = -1;
    private static float scale = 1.0f;

    private static int mainBgColorIndex = 0;
    private static int accentColorIndex = 0;
    private static int cardBgColorIndex = 0;
    private static int outlineColorIndex = 0;

    private static int fontStyleIndex = 0;
    private static int prevFontStyleIndex = 0;
    private static long fontAnimStartMs = 0;
    private static int fontAnimDir = 1;

    private static boolean guiSoundEnabled = true;
    private static int guiSoundIndex = 0;

    private static Category selectedCategory = Category.COMBAT;
    public static final List<VisualModule> MODULES = new ArrayList<>();

    private static VisualModule listeningModule = null;

    // Переменная для скролла
    private static float scrollOffset = 0;

    static {
        MODULES.add(new VisualModule("TriggerBot", "Автоудар по цели под прицелом", Category.COMBAT, false));
        MODULES.add(new VisualModule("AimBot", "Плавное наведение на цель", Category.COMBAT, false));
        MODULES.add(new VisualModule("AimBotHUD", "Отображает статус AimBot на экране", Category.RENDER, false));
        MODULES.add(new VisualModule("PlayerESP", "Красивая обводка и подсветка игроков", Category.RENDER, false));
        MODULES.add(new VisualModule("Sprint", "Автоматический бег при движении вперёд", Category.MOVEMENT, true));
        MODULES.add(new VisualModule("Watermark", "Отображает логотип клиента и FPS в углу", Category.HUD, true));
    }

    private static final ColorOption[] MAIN_BG_COLORS = {
        new ColorOption("Графит",    0xEC131316),
        new ColorOption("Обсидиан",  0xF20B0B0E),
        new ColorOption("Бордо",     0xEC1A1012),
        new ColorOption("Ночь",      0xEC10141D),
        new ColorOption("Изумруд",   0xEC101916),
        new ColorOption("Аметист",   0xEC17111E),
        new ColorOption("Шоколад",   0xEC191410),
        new ColorOption("Сталь",     0xEC1A1D22)
    };

    private static final ColorOption[] ACCENT_COLORS = {
        new ColorOption("Красный",    0xFFFF4D4D),
        new ColorOption("Оранжевый",  0xFFFF8C24),
        new ColorOption("Золотой",    0xFFEAB308),
        new ColorOption("Изумрудный", 0xFF10B981),
        new ColorOption("Мятный",     0xFF06B6D4),
        new ColorOption("Синий",      0xFF3B82F6),
        new ColorOption("Фиолетовый", 0xFFA855F7),
        new ColorOption("Розовый",    0xFFEC4899),
        new ColorOption("Белый",      0xFFF4F4F5)
    };

    private static final ColorOption[] CARD_BG_COLORS = {
        new ColorOption("Тёмный",    0xFF18181D),
        new ColorOption("Глубокий",  0xFF111115),
        new ColorOption("Светлее",   0xFF222228),
        new ColorOption("Красный",   0xFF241518),
        new ColorOption("Синий",     0xFF151B26),
        new ColorOption("Фиолет",    0xFF1E1626),
        new ColorOption("Изумруд",   0xFF14211D),
        new ColorOption("Стекло",    0x5526262E)
    };

    private static final ColorOption[] OUTLINE_COLORS = {
        new ColorOption("Акцент",     0x00000000),
        new ColorOption("Белый",      0x66FFFFFF),
        new ColorOption("Красный",    0xCCFF4D4D),
        new ColorOption("Оранжевый",  0xCCFF8C24),
        new ColorOption("Золотой",    0xCCEAB308),
        new ColorOption("Изумрудный", 0xCC10B981),
        new ColorOption("Мятный",     0xCC06B6D4),
        new ColorOption("Синий",      0xCC3B82F6),
        new ColorOption("Фиолетовый", 0xCCA855F7),
        new ColorOption("Розовый",    0xCCEC4899)
    };

    private static final FontPreset[] FONT_PRESETS = {
        new FontPreset("Smooth",  0.92f, false, false),
        new FontPreset("Bold",    0.95f, true,  false),
        new FontPreset("Compact", 0.82f, false, false),
        new FontPreset("Classic", 1.00f, false, true)
    };

    private static final SoundPreset[] SOUND_PRESETS = {
        new SoundPreset("Soft Click", "gui_soft_click", 1.0f),
        new SoundPreset("Pop",        "gui_pop",        1.0f),
        new SoundPreset("Bubble",     "gui_bubble",     1.0f),
        new SoundPreset("Switch",     "gui_switch",     1.0f),
        new SoundPreset("Glass",      "gui_glass",      1.0f)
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
    private int openColorDropdown = -1;

    public ClickGuiScreen() {
        super(Component.literal("Nosuf ClickGUI"));
    }
    
    @Override
    protected void init() {
        super.init();
        this.openTimeMs = System.currentTimeMillis();
        this.openColorDropdown = -1;
        this.listeningModule = null;
        scrollOffset = 0; // Сбрасываем скролл при открытии

        if (savedX < 0 || savedY < 0) {
            savedX = (this.width - BASE_WIDTH * scale) / 2f;
            savedY = (this.height - BASE_HEIGHT * scale) / 2f;
        }
        clampPosition();
        this.guiX = savedX;
        this.guiY = savedY;
    }

    private int getMainBgColor() { return MAIN_BG_COLORS[mainBgColorIndex].color; }

    private int getSidebarBgColor() {
        int bg = getMainBgColor();
        int a = Math.min(255, ((bg >>> 24) & 0xFF) + 10);
        int r = Math.max(0, ((bg >>> 16) & 0xFF) - 6);
        int g = Math.max(0, ((bg >>> 8) & 0xFF) - 6);
        int b = Math.max(0, (bg & 0xFF) - 6);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private int getAccentColor() { return ACCENT_COLORS[accentColorIndex].color; }
    private int getAccentSoftColor() { return (0x33 << 24) | (getAccentColor() & 0x00FFFFFF); }
    private int getCardBgColor() { return CARD_BG_COLORS[cardBgColorIndex].color; }

    private int getOutlineColor() {
        if (outlineColorIndex == 0) return (0xCC << 24) | (getAccentColor() & 0x00FFFFFF);
        return OUTLINE_COLORS[outlineColorIndex].color;
    }

    private void playGuiSound() {
        if (!guiSoundEnabled) return;
        SoundPreset preset = SOUND_PRESETS[guiSoundIndex];
        Identifier soundId = Identifier.fromNamespaceAndPath("nosuf", preset.soundId);
        SoundEvent event = BuiltInRegistries.SOUND_EVENT.getValue(soundId);
        if (event != null) Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(event, preset.pitch, 0.6f));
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

    private float getFontSwitchProgress() {
        if (fontAnimStartMs == 0) return 1.0f;
        float elapsed = (System.currentTimeMillis() - fontAnimStartMs) / 240.0f;
        float t = Math.max(0f, Math.min(1f, elapsed));
        return 1f - (float) Math.pow(1f - t, 3);
    }

    private void drawTextWithPreset(GuiGraphicsExtractor g, String text, float x, float y, int color, FontPreset fp) {
        Component comp = Component.literal(text).withStyle(Style.EMPTY.withBold(fp.bold));
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(fp.scale, fp.scale);
        g.text(this.font, comp, 0, 0, color, fp.shadow);
        g.pose().popMatrix();
    }

    private void drawStyledText(GuiGraphicsExtractor g, String text, float x, float y, int color) {
        float prog = getFontSwitchProgress();
        FontPreset current = FONT_PRESETS[fontStyleIndex];
        if (prog >= 0.999f || prevFontStyleIndex == fontStyleIndex) {
            drawTextWithPreset(g, text, x, y, color, current);
            return;
        }
        FontPreset prev = FONT_PRESETS[prevFontStyleIndex];
        float slideOffset = 10f * fontAnimDir;
        float prevAlpha = 1f - prog;
        if (prevAlpha > 0.04f) drawTextWithPreset(g, text, x - slideOffset * prog, y, withAlpha(color, prevAlpha), prev);
        if (prog > 0.04f) drawTextWithPreset(g, text, x + slideOffset * (1f - prog), y, withAlpha(color, prog), current);
    }

    private ColorOption[] getPaletteForSlot(int slot) {
        return switch (slot) {
            case 0 -> MAIN_BG_COLORS;
            case 1 -> ACCENT_COLORS;
            case 2 -> CARD_BG_COLORS;
            default -> OUTLINE_COLORS;
        };
    }

    private int getSelectedColorForSlot(int slot) {
        return switch (slot) {
            case 0 -> MAIN_BG_COLORS[mainBgColorIndex].color;
            case 1 -> ACCENT_COLORS[accentColorIndex].color;
            case 2 -> CARD_BG_COLORS[cardBgColorIndex].color;
            default -> getOutlineColor();
        };
    }

    private void setSelectedIndexForSlot(int slot, int index) {
        switch (slot) {
            case 0 -> mainBgColorIndex = index;
            case 1 -> accentColorIndex = index;
            case 2 -> cardBgColorIndex = index;
            case 3 -> outlineColorIndex = index;
        }
    }

    // === ОБРАБОТКА СКРОЛЛА КОЛЕСИКОМ ===
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        double contentX = isMirrored() ? 0 : SIDEBAR_WIDTH;
        double contentW = BASE_WIDTH - SIDEBAR_WIDTH;
        float animY = getAnimatedY();
        double lx = (mouseX - guiX) / scale;
        double ly = (mouseY - animY) / scale;

        // Проверяем, что курсор находится в области модулей
        if (lx >= contentX && lx <= contentX + contentW && ly >= 48 && ly <= BASE_HEIGHT) {
            scrollOffset += (float) (verticalAmount * 20);
            // Ограничиваем скролл (вверх до 0, вниз до -600 чтобы далеко не улетало)
            if (scrollOffset > 0) scrollOffset = 0;
            if (scrollOffset < -600) scrollOffset = -600;
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        float animY = getAnimatedY();
        double lx = (mouseX - guiX) / scale;
        double ly = (mouseY - animY) / scale;
        
        // Координата Y с учетом скролла
        double modLy = ly - scrollOffset;

        if (!isInside(lx, ly, 0, 0, BASE_WIDTH, BASE_HEIGHT)) {
            searchFocused = false;
            openColorDropdown = -1;
            return super.mouseClicked(event, doubleClick);
        }

        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
            this.dragging = true;
            this.dragOffsetX = mouseX - guiX;
            this.dragOffsetY = mouseY - guiY;
            return true;
        }

        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick);

        boolean mirrored = isMirrored();
        int sidebarX = mirrored ? (BASE_WIDTH - SIDEBAR_WIDTH) : 0;
        int contentX = mirrored ? 0 : SIDEBAR_WIDTH;
        int contentW = BASE_WIDTH - SIDEBAR_WIDTH;

        // Обработка выпадающего списка цветов (в настройках)
        if (selectedCategory == Category.SETTINGS && openColorDropdown != -1) {
            int cardX = contentX + 10;
            int cardW = contentW - 20;
            int themeY = 104;
            int colW = (cardW - 20 - 6) / 2;
            int col = openColorDropdown % 2;
            int row = openColorDropdown / 2;
            int bx = cardX + 10 + col * (colW + 6);
            int by = themeY + 21 + row * 22;

            ColorOption[] palette = getPaletteForSlot(openColorDropdown);
            int dropX = bx + colW - 86;
            int dropY = by + 19;
            int dropW = 86;
            int itemH = 14;
            int dropH = palette.length * itemH + 4;

            if (isInside(lx, ly, dropX, dropY, dropW, dropH)) {
                int clickedIdx = (int) ((ly - dropY - 2) / itemH);
                if (clickedIdx >= 0 && clickedIdx < palette.length) {
                    setSelectedIndexForSlot(openColorDropdown, clickedIdx);
                    openColorDropdown = -1;
                    playGuiSound();
                }
                return true;
            } else openColorDropdown = -1;
        }

        // Обработка кликов по категориям (Сайдбар)
        int catY = 48;
        for (Category cat : Category.values()) {
            int itemY = (cat == Category.SETTINGS) ? (BASE_HEIGHT - 32) : catY;
            if (isInside(lx, ly, sidebarX + 8, itemY - 4, SIDEBAR_WIDTH - 16, 22)) {
                if (selectedCategory != cat) {
                    selectedCategory = cat;
                    searchQuery = "";
                    searchFocused = false;
                    openColorDropdown = -1;
                    scrollOffset = 0; // Сбрасываем скролл при смене категории
                    playGuiSound();
                }
                return true;
            }
            if (cat != Category.SETTINGS) catY += 28;
        }

        int topY = 10;
        int searchW = contentW - 20;
        int searchX = contentX + 10;

        if (selectedCategory != Category.SETTINGS) {
            // Поиск
            if (isInside(lx, ly, searchX, topY, searchW, 20)) { searchFocused = true; playGuiSound(); return true; }
            else searchFocused = false;

            // Клики по модулям (используем modLy с учетом скролла)
            int modY = 48;
            for (VisualModule mod : MODULES) {
                boolean matchesSearch = !searchQuery.isEmpty() && mod.name.toLowerCase().contains(searchQuery.toLowerCase());
                if (searchQuery.isEmpty() && mod.category != selectedCategory) continue;
                if (!searchQuery.isEmpty() && !matchesSearch) continue;

                int cardX = contentX + 10;
                int cardW = contentW - 20;
                
                if (isInside(lx, modLy, cardX, modY, cardW, 38)) {
                    if (isInside(lx, modLy, cardX + cardW - 25, modY + 11, 20, 16)) { listeningModule = mod; playGuiSound(); return true; }
                    if (isInside(lx, modLy, cardX + 10, modY + 13, 12, 12)) {
                        mod.enabled = !mod.enabled;
                        if (mod.name.equals("TriggerBot")) ConditionChecker.enabled = mod.enabled;
                        if (mod.name.equals("AimBot")) AimBot.enabled = mod.enabled;
                        ConfigManager.save();
                        playGuiSound(); return true;
                    }
                    mod.expanded = !mod.expanded;
                    playGuiSound(); return true;
                }
                
                modY += 44;

                // Клики по настройкам модулей
                if (mod.expanded) {
                    int subY = modY - 5;
                    if (mod.name.equals("TriggerBot")) {
                        if (isInside(lx, modLy, cardX + 10, subY + 5, 200, 15))  { ConditionChecker.onlyCrits = !ConditionChecker.onlyCrits; ConfigManager.save(); playGuiSound(); return true; }
                        if (isInside(lx, modLy, cardX + 10, subY + 25, 200, 15)) { ConditionChecker.onlySword = !ConditionChecker.onlySword; ConfigManager.save(); playGuiSound(); return true; }
                        if (isInside(lx, modLy, cardX + 10, subY + 45, 200, 15)) { ConditionChecker.sprintReset = !ConditionChecker.sprintReset; ConfigManager.save(); playGuiSound(); return true; }
                        if (isInside(lx, modLy, cardX + 10, subY + 65, 200, 15)) { ConditionChecker.waterAttack = !ConditionChecker.waterAttack; ConfigManager.save(); playGuiSound(); return true; }
                        
                        if (isInside(lx, modLy, cardX + 10, subY + 85, 20, 15))  { ConditionChecker.minCooldown--; if (ConditionChecker.minCooldown < 0) ConditionChecker.minCooldown = 0; ConfigManager.save(); playGuiSound(); return true; }
                        if (isInside(lx, modLy, cardX + 35, subY + 85, 20, 15))  { ConditionChecker.minCooldown++; if (ConditionChecker.minCooldown > 100) ConditionChecker.minCooldown = 100; ConfigManager.save(); playGuiSound(); return true; }
                        
                        if (isInside(lx, modLy, cardX + 10, subY + 105, 20, 15)) { ConditionChecker.maxCooldown--; if (ConditionChecker.maxCooldown < 0) ConditionChecker.maxCooldown = 0; ConfigManager.save(); playGuiSound(); return true; }
                        if (isInside(lx, modLy, cardX + 35, subY + 105, 20, 15)) { ConditionChecker.maxCooldown++; if (ConditionChecker.maxCooldown > 100) ConditionChecker.maxCooldown = 100; ConfigManager.save(); playGuiSound(); return true; }
                    }
                    else if (mod.name.equals("AimBot")) {
                        if (isInside(lx, modLy, cardX + 10, subY + 5, 200, 15))  { AimBot.onlySword = !AimBot.onlySword; ConfigManager.save(); playGuiSound(); return true; }
                        if (isInside(lx, modLy, cardX + 10, subY + 25, 200, 15)) { AimBot.onlyX = !AimBot.onlyX; ConfigManager.save(); playGuiSound(); return true; }
                        if (isInside(lx, modLy, cardX + 10, subY + 45, 200, 15)) { AimBot.smooth = !AimBot.smooth; ConfigManager.save(); playGuiSound(); return true; }
                        if (isInside(lx, modLy, cardX + 10, subY + 65, 200, 15)) { AimBot.beforeHitbox = !AimBot.beforeHitbox; ConfigManager.save(); playGuiSound(); return true; }
                        if (isInside(lx, modLy, cardX + 10, subY + 85, 200, 15)) { AimBot.useInOut = !AimBot.useInOut; ConfigManager.save(); playGuiSound(); return true; }

                        if (isInside(lx, modLy, cardX + 10, subY + 105, 20, 15))  { AimBot.range = Math.max(1.0, AimBot.range - 0.5); ConfigManager.save(); playGuiSound(); return true; }
                        if (isInside(lx, modLy, cardX + 35, subY + 105, 20, 15))  { AimBot.range = Math.min(6.0, AimBot.range + 0.5); ConfigManager.save(); playGuiSound(); return true; }
                        
                        if (isInside(lx, modLy, cardX + 10, subY + 125, 20, 15))  { AimBot.fov = Math.max(30.0, AimBot.fov - 10.0); ConfigManager.save(); playGuiSound(); return true; }
                        if (isInside(lx, modLy, cardX + 35, subY + 125, 20, 15))  { AimBot.fov = Math.min(360.0, AimBot.fov + 10.0); ConfigManager.save(); playGuiSound(); return true; }

                        if (isInside(lx, modLy, cardX + 10, subY + 145, 20, 15))  { AimBot.speed = Math.max(0.05, AimBot.speed - 0.05); ConfigManager.save(); playGuiSound(); return true; }
                        if (isInside(lx, modLy, cardX + 35, subY + 145, 20, 15))  { AimBot.speed = Math.min(1.0, AimBot.speed + 0.05); ConfigManager.save(); playGuiSound(); return true; }

                        if (isInside(lx, modLy, cardX + 10, subY + 165, 20, 15))  { AimBot.aimHeight = Math.max(0.1, AimBot.aimHeight - 0.05); ConfigManager.save(); playGuiSound(); return true; }
                        if (isInside(lx, modLy, cardX + 35, subY + 165, 20, 15))  { AimBot.aimHeight = Math.min(1.0, AimBot.aimHeight + 0.05); ConfigManager.save(); playGuiSound(); return true; }
                    }
                    if (mod.name.equals("TriggerBot")) modY += 140;
                    else if (mod.name.equals("AimBot")) modY += 190;
                    else modY += 75;
                }
            }
        } else {
            // Настройки (Settings)
            int cardX = contentX + 10;
            int cardW = contentW - 20;

            int fontY = 44;
            int fBtnW = (cardW - 20 - 16) / 5;
            for (int i = 0; i < FONT_PRESETS.length; i++) {
                int r = i / 5;
                int c = i % 5;
                int bx = cardX + 10 + c * (fBtnW + 4);
                int by = fontY + 17 + r * 18;
                if (isInside(lx, ly, bx, by, fBtnW, 15)) {
                    if (fontStyleIndex != i) {
                        prevFontStyleIndex = fontStyleIndex;
                        fontAnimDir = (i > fontStyleIndex) ? 1 : -1;
                        fontStyleIndex = i;
                        fontAnimStartMs = System.currentTimeMillis();
                        playGuiSound();
                    }
                    return true;
                }
            }

            int themeY = 104;
            int colW = (cardW - 20 - 6) / 2;
            for (int slot = 0; slot < 4; slot++) {
                int col = slot % 2;
                int row = slot / 2;
                int bx = cardX + 10 + col * (colW + 6);
                int by = themeY + 21 + row * 22;
                if (isInside(lx, ly, bx, by, colW, 18)) {
                    openColorDropdown = (openColorDropdown == slot) ? -1 : slot;
                    playGuiSound();
                    return true;
                }
            }

            int scaleY = 178;
            if (isInside(lx, ly, cardX + cardW - 76, scaleY + 6, 20, 17)) {
                scale = Math.max(0.7f, Math.round((scale - 0.1f) * 10f) / 10f);
                clampPosition(); guiX = savedX; guiY = savedY;
                playGuiSound(); return true;
            }
            if (isInside(lx, ly, cardX + cardW - 30, scaleY + 6, 20, 17)) {
                scale = Math.min(1.5f, Math.round((scale + 0.1f) * 10f) / 10f);
                clampPosition(); guiX = savedX; guiY = savedY;
                playGuiSound(); return true;
            }

            int soundY = 214;
            if (isInside(lx, ly, cardX + cardW - 46, soundY + 5, 36, 15)) {
                guiSoundEnabled = !guiSoundEnabled;
                playGuiSound(); return true;
            }
            int sBtnW = (cardW - 20 - 16) / 5;
            for (int i = 0; i < SOUND_PRESETS.length; i++) {
                int sbx = cardX + 10 + i * (sBtnW + 4);
                if (isInside(lx, ly, sbx, soundY + 25, sBtnW, 16)) {
                    guiSoundIndex = i; guiSoundEnabled = true;
                    playGuiSound(); return true;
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
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) this.dragging = false;
        return super.mouseReleased(event);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        int bgMain = getMainBgColor();
        int bgSidebar = getSidebarBgColor();
        int accent = getAccentColor();
        int accentSoft = getAccentSoftColor();
        int cardBg = getCardBgColor();
        int outline = getOutlineColor();

        float animY = getAnimatedY();
        boolean mirrored = isMirrored();

        double localMouseX = (mouseX - guiX) / scale;
        double localMouseY = (mouseY - animY) / scale;

        g.pose().pushMatrix();
        g.pose().translate(guiX, animY);
        g.pose().scale(scale, scale);

        drawFastRoundedRect(g, 0, 0, BASE_WIDTH, BASE_HEIGHT, 9, bgMain);
        drawFullRoundedOutline(g, 0, 0, BASE_WIDTH, BASE_HEIGHT, 9, outline);

        int sidebarX = mirrored ? (BASE_WIDTH - SIDEBAR_WIDTH) : 0;
        int contentX = mirrored ? 0 : SIDEBAR_WIDTH;
        int contentW = BASE_WIDTH - SIDEBAR_WIDTH;

        drawFastSidebar(g, sidebarX, 0, SIDEBAR_WIDTH, BASE_HEIGHT, 9, bgSidebar, mirrored);

        int dividerX = mirrored ? contentW : SIDEBAR_WIDTH;
        g.fill(dividerX, 0, dividerX + 1, BASE_HEIGHT, 0x1FFFFFFF);

        g.text(this.font, Component.literal("✦"), sidebarX + 14, 16, accent, false);
        drawStyledText(g, "Nosuf", sidebarX + 26, 16, 0xFFFFFFFF);

        int catY = 48;
        for (Category cat : Category.values()) {
            boolean isSettings = (cat == Category.SETTINGS);
            int itemY = isSettings ? (BASE_HEIGHT - 32) : catY;

            if (isSettings) g.fill(sidebarX + 10, itemY - 10, sidebarX + SIDEBAR_WIDTH - 10, itemY - 9, 0x1FFFFFFF);

            boolean active = (cat == selectedCategory);
            boolean hovered = isInside(localMouseX, localMouseY, sidebarX + 8, itemY - 4, SIDEBAR_WIDTH - 16, 22);

            if (active) {
                drawFastRoundedRect(g, sidebarX + 8, itemY - 4, SIDEBAR_WIDTH - 16, 22, 6, accentSoft);
                int indicatorX = mirrored ? (sidebarX + SIDEBAR_WIDTH - 11) : (sidebarX + 8);
                g.fill(indicatorX, itemY - 1, indicatorX + 2, itemY + 15, accent);
            } else if (hovered) {
                drawFastRoundedRect(g, sidebarX + 8, itemY - 4, SIDEBAR_WIDTH - 16, 22, 6, 0x16FFFFFF);
            }

            int textColor = active ? accent : (hovered ? 0xFFE4E4E7 : 0xFF9CA3AF);
            drawStyledText(g, cat.title, sidebarX + 18, itemY + 3, textColor);

            if (!isSettings) catY += 28;
        }

        int topY = 10;
        int searchW = contentW - 20;
        int searchX = contentX + 10;

        if (selectedCategory != Category.SETTINGS) {
            // Поиск
            drawFastRoundedRect(g, searchX, topY, searchW, 20, 6, cardBg);
            if (searchFocused) drawFullRoundedOutline(g, searchX, topY, searchW, 20, 6, outline);

            String displaySearch = searchQuery.isEmpty() && !searchFocused ? "Search..." : searchQuery + (searchFocused && (System.currentTimeMillis() / 500) % 2 == 0 ? "_" : "");
            int searchTextColor = searchQuery.isEmpty() && !searchFocused ? 0xFF71717A : 0xFFFFFFFF;
            drawStyledText(g, displaySearch, searchX + 8, topY + 6, searchTextColor);

            g.fill(contentX, 38, contentX + contentW, 39, 0x1FFFFFFF);

            // === ВКЛЮЧАЕМ ОБРЕЗКУ (SCISSOR) ===
            // Обрезаем область от линии под поиском до низа GUI
            int scissorX1 = (int) (guiX + contentX * scale);
            int scissorY1 = (int) (animY + 39 * scale);
            int scissorX2 = (int) (guiX + (contentX + contentW) * scale);
            int scissorY2 = (int) (animY + BASE_HEIGHT * scale);
            g.enableScissor(scissorX1, scissorY1, scissorX2, scissorY2);

            int modY = 48 + (int) scrollOffset; // Применяем скролл

            for (VisualModule mod : MODULES) {
                boolean matchesSearch = !searchQuery.isEmpty() && mod.name.toLowerCase().contains(searchQuery.toLowerCase());
                if (searchQuery.isEmpty() && mod.category != selectedCategory) continue;
                if (!searchQuery.isEmpty() && !matchesSearch) continue;

                int cardX = contentX + 10;
                int cardW = contentW - 20;
                int cardH = 38;
                // Ховер считается с учетом скролла
                boolean modHovered = isInside(localMouseX, localMouseY - scrollOffset, cardX, modY, cardW, cardH);

                int cBg = mod.enabled ? brighten(cardBg, 10) : (modHovered ? brighten(cardBg, 5) : cardBg);
                drawFastRoundedRect(g, cardX, modY, cardW, cardH, 7, cBg);
                if (mod.enabled) drawFullRoundedOutline(g, cardX, modY, cardW, cardH, 7, outline);

                drawFastRoundedRect(g, cardX + 10, modY + 13, 12, 12, 3, mod.enabled ? accent : 0xFF333333);
                if (mod.enabled) g.fill(cardX + 13, modY + 16, cardX + 19, modY + 22, 0xFF000000);

                String diamond = mod.enabled ? "✦ " : "✧ ";
                int titleColor = mod.enabled ? accent : 0xFFA1A1AA;
                drawStyledText(g, diamond + mod.name, cardX + 28, modY + 8, titleColor);
                drawStyledText(g, mod.description, cardX + 28, modY + 21, 0xFF9CA3AF);

                int bindBtnX = cardX + cardW - 25;
                drawFastRoundedRect(g, bindBtnX, modY + 11, 20, 16, 4, listeningModule == mod ? accent : brighten(cardBg, 15));
                
                String bindText = mod.boundKey == -1 ? "..." : InputConstants.Type.KEYBOARD.getOrCreate(mod.boundKey).getDisplayName().getString();
                drawStyledText(g, bindText, bindBtnX + 4, modY + 15, 0xFFFFFFFF);

                modY += 44;

                if (mod.expanded) {
                    int subY = modY - 5;
                    int subBg = brighten(cardBg, 3);
                    int subHeight = mod.name.equals("TriggerBot") ? 130 : (mod.name.equals("AimBot") ? 190 : 75);
                    drawFastRoundedRect(g, cardX + 10, subY, cardW - 20, subHeight, 5, subBg);
                    drawFullRoundedOutline(g, cardX + 10, subY, cardW - 20, subHeight, 5, 0x33FFFFFF);

                    if (mod.name.equals("TriggerBot")) {
                        drawStyledText(g, "Only Crits: " + (ConditionChecker.onlyCrits ? "ON" : "OFF"), cardX + 15, subY + 5, ConditionChecker.onlyCrits ? accent : 0xFFA1A1AA);
                        drawStyledText(g, "Only Sword: " + (ConditionChecker.onlySword ? "ON" : "OFF"), cardX + 15, subY + 25, ConditionChecker.onlySword ? accent : 0xFFA1A1AA);
                        drawStyledText(g, "Sprint Reset: " + (ConditionChecker.sprintReset ? "ON" : "OFF"), cardX + 15, subY + 45, ConditionChecker.sprintReset ? accent : 0xFFA1A1AA);
                        drawStyledText(g, "Water Attack: " + (ConditionChecker.waterAttack ? "ON" : "OFF"), cardX + 15, subY + 65, ConditionChecker.waterAttack ? accent : 0xFFA1A1AA);
                        
                        drawStyledText(g, "Min: " + ConditionChecker.minCooldown + "%", cardX + 65, subY + 85, 0xFFFFFFFF);
                        drawStyledText(g, "Max: " + ConditionChecker.maxCooldown + "%", cardX + 65, subY + 105, 0xFFFFFFFF);
                        
                        drawStyledText(g, "-", cardX + 15, subY + 85, accent);
                        drawStyledText(g, "+", cardX + 40, subY + 85, accent);
                        drawStyledText(g, "-", cardX + 15, subY + 105, accent);
                        drawStyledText(g, "+", cardX + 40, subY + 105, accent);
                    } 
                    else if (mod.name.equals("AimBot")) {
                        drawStyledText(g, "Only Sword: " + (AimBot.onlySword ? "ON" : "OFF"), cardX + 15, subY + 5, AimBot.onlySword ? accent : 0xFFA1A1AA);
                        drawStyledText(g, "Only X: " + (AimBot.onlyX ? "ON" : "OFF"), cardX + 15, subY + 25, AimBot.onlyX ? accent : 0xFFA1A1AA);
                        drawStyledText(g, "Smooth: " + (AimBot.smooth ? "ON" : "OFF"), cardX + 15, subY + 45, AimBot.smooth ? accent : 0xFFA1A1AA);
                        drawStyledText(g, "Before Hitbox: " + (AimBot.beforeHitbox ? "ON" : "OFF"), cardX + 15, subY + 65, AimBot.beforeHitbox ? accent : 0xFFA1A1AA);
                        drawStyledText(g, "In/Out: " + (AimBot.useInOut ? "ON" : "OFF"), cardX + 15, subY + 85, AimBot.useInOut ? accent : 0xFFA1A1AA);

                        drawStyledText(g, "Range: " + String.format("%.1f", AimBot.range), cardX + 65, subY + 105, 0xFFFFFFFF);
                        drawStyledText(g, "FOV: " + (int)AimBot.fov, cardX + 65, subY + 125, 0xFFFFFFFF);
                        drawStyledText(g, "Speed: " + String.format("%.2f", AimBot.speed), cardX + 65, subY + 145, 0xFFFFFFFF);
                        drawStyledText(g, "Height: " + String.format("%.2f", AimBot.aimHeight), cardX + 65, subY + 165, 0xFFFFFFFF);

                        drawStyledText(g, "-", cardX + 15, subY + 105, accent);
                        drawStyledText(g, "+", cardX + 40, subY + 105, accent);
                        drawStyledText(g, "-", cardX + 15, subY + 125, accent);
                        drawStyledText(g, "+", cardX + 40, subY + 125, accent);
                        drawStyledText(g, "-", cardX + 15, subY + 145, accent);
                        drawStyledText(g, "+", cardX + 40, subY + 145, accent);
                        drawStyledText(g, "-", cardX + 15, subY + 165, accent);
                        drawStyledText(g, "+", cardX + 40, subY + 165, accent);
                    }
                    else {
                        drawStyledText(g, "Нет доступных настроек.", cardX + 15, subY + 10, 0xFFA1A1AA);
                    }
                    modY += subHeight;
                }
            }
            // === ВЫКЛЮЧАЕМ ОБРЕЗКУ ===
            g.disableScissor();
        } else {
            // Настройки (Settings)
            drawStyledText(g, "Settings", contentX + 12, topY + 6, 0xFFFFFFFF);
            g.fill(contentX, 38, contentX + contentW, 39, 0x1FFFFFFF);

            int cardX = contentX + 10;
            int cardW = contentW - 20;

            int fontY = 44;
            drawFastRoundedRect(g, cardX, fontY, cardW, 55, 7, cardBg);
            drawStyledText(g, "Шрифт: " + FONT_PRESETS[fontStyleIndex].name, cardX + 10, fontY + 5, 0xFFE4E4E7);
            int fBtnW = (cardW - 20 - 16) / 5;
            for (int i = 0; i < FONT_PRESETS.length; i++) {
                int r = i / 5;
                int c = i % 5;
                int bx = cardX + 10 + c * (fBtnW + 4);
                int by = fontY + 17 + r * 18;
                boolean sel = (i == fontStyleIndex);
                boolean hov = isInside(localMouseX, localMouseY, bx, by, fBtnW, 15);
                drawFastRoundedRect(g, bx, by, fBtnW, 15, 4, sel ? accentSoft : (hov ? brighten(cardBg, 14) : brighten(cardBg, 7)));
                if (sel) drawFullRoundedOutline(g, bx, by, fBtnW, 15, 4, outline);

                String shortName = FONT_PRESETS[i].name.split(" ")[0];
                if (shortName.length() > 6) shortName = shortName.substring(0, 6) + ".";
                drawStyledText(g, shortName, bx + 4, by + 4, sel ? accent : 0xFFA1A1AA);
            }

            int themeY = 104;
            drawFastRoundedRect(g, cardX, themeY, cardW, 69, 7, cardBg);
            drawStyledText(g, "Цветовая палитра (нажми на квадрат)", cardX + 10, themeY + 6, 0xFFE4E4E7);

            String[] slotLabels = {"Основной фон", "Акцент / Текст", "Подфон", "Обводка"};
            int colW = (cardW - 20 - 6) / 2;
            for (int slot = 0; slot < 4; slot++) {
                int col = slot % 2;
                int row = slot / 2;
                int bx = cardX + 10 + col * (colW + 6);
                int by = themeY + 21 + row * 22;
                boolean activeDrop = (openColorDropdown == slot);

                drawFastRoundedRect(g, bx, by, colW, 18, 5, brighten(cardBg, 8));
                if (activeDrop) drawFullRoundedOutline(g, bx, by, colW, 18, 5, outline);
                drawStyledText(g, slotLabels[slot], bx + 6, by + 5, 0xFFD4D4D8);

                int sqX = bx + colW - 16;
                int sqY = by + 3;
                int previewColor = (getSelectedColorForSlot(slot) | 0xFF000000);
                drawFastRoundedRect(g, sqX, sqY, 12, 12, 3, previewColor);
                drawFullRoundedOutline(g, sqX, sqY, 12, 12, 3, 0x66FFFFFF);
            }

            int scaleY = 178;
            drawFastRoundedRect(g, cardX, scaleY, cardW, 30, 7, cardBg);
            drawStyledText(g, "Масштаб меню", cardX + 10, scaleY + 11, 0xFFE4E4E7);
            drawFastRoundedRect(g, cardX + cardW - 76, scaleY + 6, 20, 17, 4, brighten(cardBg, 10));
            drawStyledText(g, "-", cardX + cardW - 69, scaleY + 11, 0xFFFFFFFF);
            drawStyledText(g, String.format("%.1fx", scale), cardX + cardW - 52, scaleY + 11, accent);
            drawFastRoundedRect(g, cardX + cardW - 30, scaleY + 6, 20, 17, 4, brighten(cardBg, 10));
            drawStyledText(g, "+", cardX + cardW - 23, scaleY + 11, 0xFFFFFFFF);

            int soundY = 214;
            drawFastRoundedRect(g, cardX, soundY, cardW, 47, 7, cardBg);
            drawStyledText(g, "GUI Sound", cardX + 10, soundY + 8, 0xFFE4E4E7);

            drawFastRoundedRect(g, cardX + cardW - 46, soundY + 5, 36, 15, 7, guiSoundEnabled ? accentSoft : brighten(cardBg, 10));
            int knobX = guiSoundEnabled ? (cardX + cardW - 24) : (cardX + cardW - 44);
            drawFastRoundedRect(g, knobX, soundY + 7, 11, 11, 5, guiSoundEnabled ? accent : 0xFF71717A);

            int sBtnW = (cardW - 20 - 16) / 5;
            for (int i = 0; i < SOUND_PRESETS.length; i++) {
                int sbx = cardX + 10 + i * (sBtnW + 4);
                boolean sel = guiSoundEnabled && (i == guiSoundIndex);
                drawFastRoundedRect(g, sbx, soundY + 25, sBtnW, 16, 4, sel ? accentSoft : brighten(cardBg, 7));
                if (sel) drawFullRoundedOutline(g, sbx, soundY + 25, sBtnW, 16, 4, outline);
                String sLabel = SOUND_PRESETS[i].name.equals("Soft Click") ? "Soft" : SOUND_PRESETS[i].name;
                drawStyledText(g, sLabel, sbx + 5, soundY + 29, sel ? accent : 0xFFA1A1AA);
            }
            if (openColorDropdown != -1) {
                ColorOption[] palette = getPaletteForSlot(openColorDropdown);
                int col = openColorDropdown % 2;
                int row = openColorDropdown / 2;
                int bx = cardX + 10 + col * (colW + 6);
                int by = themeY + 21 + row * 22;

                int dropX = bx + colW - 86;
                int dropY = by + 19;
                int dropW = 86;
                int itemH = 14;
                int dropH = palette.length * itemH + 4;

                drawFastRoundedRect(g, dropX, dropY, dropW, dropH, 5, 0xF8101014);
                drawFullRoundedOutline(g, dropX, dropY, dropW, dropH, 5, outline);

                for (int i = 0; i < palette.length; i++) {
                    int iy = dropY + 2 + i * itemH;
                    boolean itemHov = isInside(localMouseX, localMouseY, dropX + 2, iy, dropW - 4, itemH);
                    if (itemHov) drawFastRoundedRect(g, dropX + 2, iy, dropW - 4, itemH, 3, accentSoft);
                    int dotColor = (i == 0 && openColorDropdown == 3) ? accent : (palette[i].color | 0xFF000000);
                    drawFastRoundedRect(g, dropX + 5, iy + 3, 8, 8, 2, dotColor);
                    drawStyledText(g, palette[i].name, dropX + 16, iy + 3, itemHov ? 0xFFFFFFFF : 0xFFD4D4D8);
                }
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
        if (listeningModule != null) {
            if (event.key() == InputConstants.KEY_ESCAPE) {
                listeningModule.boundKey = -1;
            } else {
                InputConstants.Key newKey = InputConstants.Type.KEYBOARD.getOrCreate(event.key());
                if (listeningModule.name.equals("TriggerBot")) {
                    TemplateModClient.TRIGGER_BOT_KEY.setKey(newKey);
                } else if (listeningModule.name.equals("AimBot")) {
                    TemplateModClient.AIM_BOT_KEY.setKey(newKey);
                }
                listeningModule.boundKey = newKey.getValue();
            }
            listeningModule = null;
            playGuiSound();
            return true;
        }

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
        if (event.key() == InputConstants.KEY_ESCAPE && openColorDropdown != -1) {
            openColorDropdown = -1;
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() { return false; }

    private boolean isInside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private int withAlpha(int color, float alphaFactor) {
        int a = (color >>> 24) & 0xFF;
        int newA = Math.max(0, Math.min(255, Math.round(a * alphaFactor)));
        return (newA << 24) | (color & 0x00FFFFFF);
    }

    private int brighten(int color, int amount) {
        int a = (color >>> 24) & 0xFF;
        int r = Math.min(255, Math.max(0, ((color >>> 16) & 0xFF) + amount));
        int g = Math.min(255, Math.max(0, ((color >>> 8) & 0xFF) + amount));
        int b = Math.min(255, Math.max(0, (color & 0xFF) + amount));
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private void drawFastRoundedRect(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w / 2, h / 2));
        if (r <= 0) { g.fill(x, y, x + w, y + h, color); return; }
        g.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            float dy = r - i - 0.5f;
            int dx = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            g.fill(x + dx, y + i, x + w - dx, y + i + 1, color);
            g.fill(x + dx, y + h - 1 - i, x + w - dx, y + h - i, color);
        }
    }

    private void drawFastSidebar(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color, boolean roundRight) {
        r = Math.min(r, Math.min(w / 2, h / 2));
        g.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            float dy = r - i - 0.5f;
            int dx = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            int left = roundRight ? x : (x + dx);
            int right = roundRight ? (x + w - dx) : (x + w);
            g.fill(left, y + i, right, y + i + 1, color);
            g.fill(left, y + h - 1 - i, right, y + h - i, color);
        }
    }

    private void drawFullRoundedOutline(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w / 2, h / 2));
        if (r <= 0) {
            g.fill(x, y, x + w, y + 1, color);
            g.fill(x, y + h - 1, x + w, y + h, color);
            g.fill(x, y, x + 1, y + h, color);
            g.fill(x + w - 1, y, x + w, y + h, color);
            return;
        }
        g.fill(x + r, y, x + w - r, y + 1, color);
        g.fill(x + r, y + h - 1, x + w - r, y + h, color);
        g.fill(x, y + r, x + 1, y + h - r, color);
        g.fill(x + w - 1, y + r, x + w, y + h - r, color);

        int prevDx = r;
        for (int i = 0; i < r; i++) {
            float dy = r - i - 0.5f;
            int dx = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            int span = Math.max(1, prevDx - dx);
            g.fill(x + dx, y + i, x + dx + span, y + i + 1, color);
            g.fill(x + w - dx - span, y + i, x + w - dx, y + i + 1, color);
            g.fill(x + dx, y + h - 1 - i, x + dx + span, y + h - i, color);
            g.fill(x + w - dx - span, y + h - 1 - i, x + w - dx, y + h - i, color);
            prevDx = dx;
        }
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
        public int boundKey = -1;
        public boolean expanded = false;

        public VisualModule(String name, String description, Category category, boolean enabled) {
            this.name = name;
            this.description = description;
            this.category = category;
            this.enabled = enabled;
        }
    }

    private record ColorOption(String name, int color) {}
    private record FontPreset(String name, float scale, boolean bold, boolean shadow) {}
    private record SoundPreset(String name, String soundId, float pitch) {}

    public static boolean isModuleEnabled(String name) {
        for (VisualModule mod : MODULES) {
            if (mod.name.equals(name)) return mod.enabled;
        }
        return false;
    }

    public static int getCurrentAccentColor() { return ACCENT_COLORS[accentColorIndex].color; }
    public static int getCurrentCardBgColor() { return CARD_BG_COLORS[cardBgColorIndex].color; }

    public static int getCurrentOutlineColor() {
        if (outlineColorIndex == 0) return (0xCC << 24) | (getCurrentAccentColor() & 0x00FFFFFF);
        return OUTLINE_COLORS[outlineColorIndex].color;
    }

    @Override
    public void removed() {
        super.removed();
        ConfigManager.save(); // Сохраняем при выходе из GUI
    }
}
