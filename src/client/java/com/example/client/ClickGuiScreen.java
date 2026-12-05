package com.example.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ClickGuiScreen extends Screen {

    public enum Category {
        COMBAT("Combat"),
        MOVEMENT("Movement"),
        RENDER("Render"),
        HUD("Hud"),
        MISC("Misc"),
        FRIENDS("Friends"),
        EDIT("Edit"),
        SETTINGS("Settings");

        public final String label;

        Category(String label) {
            this.label = label;
        }
    }

    public static class ModuleEntry {
        public final String name;
        public final String description;
        public final Category category;
        public boolean enabled;
        public float toggleAnim;

        public ModuleEntry(String name, String description, Category category, boolean defaultState) {
            this.name = name;
            this.description = description;
            this.category = category;
            this.enabled = defaultState;
            this.toggleAnim = defaultState ? 1.0f : 0.0f;
        }
    }

    // Глобальное состояние модулей и тем (сохраняется между открытиями GUI)
    private static final Map<String, ModuleEntry> MODULES = new LinkedHashMap<>();
    private static Category selectedCategory = Category.COMBAT;
    private static int currentThemeIndex = 0; // 0: Obsidian Purple, 1: Cyber Emerald, 2: Crimson Dark, 3: Arctic Blue

    // Анимации переключения вкладок
    private float tabIndicatorY = 0f;
    private float contentAnimProgress = 1.0f;
    private int animDirection = 1;
    private float openAnim = 0f;

    // Скролл списка (для модулей и друзей)
    private float scrollOffset = 0f;
    private float targetScroll = 0f;

    // Поле ввода ника друга
    private EditBox friendNameBox;

    static {
        // Combat
        registerModule("KillAura", "Автоматическая атака целей вокруг", Category.COMBAT, false);
        registerModule("TriggerBot", "Удар при наведении прицела на цель", Category.COMBAT, false);
        registerModule("Criticals", "Критические удары при каждой атаке", Category.COMBAT, false);
        registerModule("Velocity", "Уменьшение отбрасывания от ударов", Category.COMBAT, false);

        // Movement
        registerModule("Sprint", "Автоматический бег при движении", Category.MOVEMENT, true);
        registerModule("Speed", "Ускорение передвижения игрока", Category.MOVEMENT, false);
        registerModule("NoSlow", "Убирает замедление при еде и натяжении лука", Category.MOVEMENT, false);
        registerModule("Flight", "Режим полёта в воздухе", Category.MOVEMENT, false);

        // Render
        registerModule("FullBright", "Максимальная яркость в темноте", Category.RENDER, true);
        registerModule("ESP", "Подсветка игроков сквозь стены", Category.RENDER, false);
        registerModule("Tracers", "Линии до ближайших игроков", Category.RENDER, false);
        registerModule("NoHurtCam", "Отключает тряску камеры при получении урона", Category.RENDER, true);

        // Hud (управляют видимостью элементов в HudRenderer)
        registerModule("Watermark", "Отображает логотип и FPS в углу экрана", Category.HUD, true);
        registerModule("TargetHUD", "Показывает HP и информацию о цели", Category.HUD, true);
        registerModule("FriendHUD", "Карточка друзей с броней и координатами", Category.HUD, true);
        registerModule("FriendArrow", "Стрелка направления к выбранному другу", Category.HUD, true);

        // Misc
        registerModule("AutoRespawn", "Мгновенное возрождение после смерти", Category.MISC, false);
        registerModule("MiddleClickPearl", "Бросок эндер-жемчуга по СКМ", Category.MISC, false);
        registerModule("FastPlace", "Убирает задержку установки блоков", Category.MISC, false);
    }

    private static void registerModule(String name, String desc, Category cat, boolean def) {
        MODULES.put(name, new ModuleEntry(name, desc, cat, def));
    }

    // --- Публичные методы для HudRenderer и HudEditScreen ---

    public static boolean isModuleEnabled(String name) {
        ModuleEntry entry = MODULES.get(name);
        return entry != null && entry.enabled;
    }

    public static int getCurrentAccentColor() {
        return switch (currentThemeIndex) {
            case 1 -> 0xFF10B981; // Cyber Emerald
            case 2 -> 0xFFEF4444; // Crimson Dark
            case 3 -> 0xFF38BDF8; // Arctic Blue
            default -> 0xFF8B5CF6; // Obsidian Purple
        };
    }

    public static int getCurrentCardBgColor() {
        return switch (currentThemeIndex) {
            case 1 -> 0xDD0B1915;
            case 2 -> 0xDD1C0D0F;
            case 3 -> 0xDD0C1622;
            default -> 0xDD13111C;
        };
    }

    public static int getCurrentOutlineColor() {
        return switch (currentThemeIndex) {
            case 1 -> 0x6610B981;
            case 2 -> 0x66EF4444;
            case 3 -> 0x6638BDF8;
            default -> 0x668B5CF6;
        };
    }

    public static String getCurrentThemeName() {
        return switch (currentThemeIndex) {
            case 1 -> "Cyber Emerald";
            case 2 -> "Crimson Dark";
            case 3 -> "Arctic Blue";
            default -> "Obsidian Purple";
        };
    }

    public ClickGuiScreen() {
        super(Component.literal("Nosuf ClickGUI"));
    }

    @Override
    protected void init() {
        super.init();
        int guiW = 460;
        int guiH = 290;
        int left = (this.width - guiW) / 2;
        int top = (this.height - guiH) / 2;

        // Инициализируем позицию индикатора без резкого прыжка при открытии
        int idx = selectedCategory.ordinal();
        this.tabIndicatorY = top + 46 + idx * 27;

        // Поле ввода ника друга (видимо только на вкладке FRIENDS)
        int contentX = left + 122;
        this.friendNameBox = new EditBox(this.font, contentX + 10, top + 68, 195, 20, Component.literal("Ник друга"));
        this.friendNameBox.setMaxLength(16);
        this.friendNameBox.setHint(Component.literal("Введите ник игрока..."));
        this.friendNameBox.setVisible(selectedCategory == Category.FRIENDS);
        this.addRenderableWidget(this.friendNameBox);

        playGuiSound(TemplateModClient.GUI_POP);
    }

    private void switchCategory(Category next) {
        if (next == Category.EDIT) {
            playGuiSound(TemplateModClient.GUI_SOFT_CLICK);
            if (this.minecraft != null) {
                this.minecraft.gui.setScreen(new HudEditScreen());
            }
            return;
        }
        if (next != selectedCategory) {
            animDirection = next.ordinal() > selectedCategory.ordinal() ? 1 : -1;
            selectedCategory = next;
            contentAnimProgress = 0.0f;
            scrollOffset = 0f;
            targetScroll = 0f;
            if (friendNameBox != null) {
                friendNameBox.setVisible(selectedCategory == Category.FRIENDS);
                if (selectedCategory == Category.FRIENDS) {
                    friendNameBox.setFocused(true);
                }
            }
            playGuiSound(TemplateModClient.GUI_BUBBLE);
        }
    }

    private void playGuiSound(SoundEvent sound) {
        if (sound != null && this.minecraft != null) {
            this.minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound, 1.0f));
        }
    }
    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        // Плавное обновление анимаций
        openAnim = Mth.lerp(0.22f, openAnim, 1.0f);
        contentAnimProgress = Math.min(1.0f, contentAnimProgress + 0.14f);
        scrollOffset = Mth.lerp(0.25f, scrollOffset, targetScroll);

        // Затемнение фона
        g.fill(0, 0, this.width, this.height, 0x8807070D);

        int guiW = 460;
        int guiH = 290;
        int left = (this.width - guiW) / 2;
        int top = (this.height - guiH) / 2;

        int accent = getCurrentAccentColor();
        int cardBg = getCurrentCardBgColor();
        int outline = getCurrentOutlineColor();

        g.pose().pushMatrix();
        float scale = 0.94f + 0.06f * openAnim;
        float cx = left + guiW / 2.0f;
        float cy = top + guiH / 2.0f;
        g.pose().translate(cx, cy);
        g.pose().scale(scale, scale);
        g.pose().translate(-cx, -cy);

        // Основной фон окна и рамка
        g.fill(left, top, left + guiW, top + guiH, 0xEE0D0D14);
        drawOutline(g, left, top, guiW, guiH, outline);

        // Сайдбар (левая панель)
        int sidebarW = 112;
        g.fill(left + 1, top + 1, left + sidebarW, top + guiH - 1, 0xFF12121C);
        g.fill(left + sidebarW, top + 1, left + sidebarW + 1, top + guiH - 1, outline);

        // Заголовок клиента в сайдбаре
        g.text(this.font, Component.literal("NOSUF"), left + 16, top + 14, accent, true);
        g.text(this.font, Component.literal("26.3"), left + 56, top + 14, 0xFF7A7A90, false);
        g.fill(left + 12, top + 32, left + sidebarW - 12, top + 33, 0x33FFFFFF);

        // Плавный переезд индикатора активной вкладки
        float targetIndicatorY = top + 44 + selectedCategory.ordinal() * 27;
        tabIndicatorY = Mth.lerp(0.26f, tabIndicatorY, targetIndicatorY);

        int indY = Math.round(tabIndicatorY);
        g.fill(left + 8, indY, left + sidebarW - 8, indY + 22, applyAlpha(accent, 0x38));
        g.fill(left + 8, indY + 3, left + 11, indY + 19, accent);

        // Отрисовка кнопок вкладок в сайдбаре
        Category[] categories = Category.values();
        for (int i = 0; i < categories.length; i++) {
            Category cat = categories[i];
            int itemY = top + 44 + i * 27;
            boolean hovered = mouseX >= left + 8 && mouseX <= left + sidebarW - 8
                    && mouseY >= itemY && mouseY <= itemY + 22;
            boolean active = (cat == selectedCategory);

            if (hovered && !active) {
                g.fill(left + 8, itemY, left + sidebarW - 8, itemY + 22, 0x1AFFFFFF);
            }

            int textColor = active ? 0xFFFFFFFF : (hovered ? 0xFFD0D0E0 : 0xFF8C8CA3);
            if (cat == Category.EDIT) {
                textColor = hovered ? accent : 0xFFB5B5CC;
            }
            g.text(this.font, Component.literal(cat.label), left + 18, itemY + 7, textColor, active);
        }

        // Правая область контента с плавным сдвигом при переключении вкладок
        int contentX = left + sidebarW + 10;
        int contentY = top + 12;
        int contentW = guiW - sidebarW - 20;
        int contentH = guiH - 24;

        // Кривая замедления (easeOutCubic)
        float ease = 1.0f - (float) Math.pow(1.0f - contentAnimProgress, 3);
        float slideY = (1.0f - ease) * 14.0f * animDirection;

        // Верхний заголовок текущей вкладки
        g.text(this.font, Component.literal(selectedCategory.label.toUpperCase()), contentX + 4, contentY + 4, 0xFFFFFFFF, true);
        g.fill(contentX + 4, contentY + 18, contentX + contentW - 4, contentY + 19, 0x26FFFFFF);

        // Обрезка области контента (scissor)
        g.enableScissor(contentX, contentY + 22, contentX + contentW, contentY + contentH);
        g.pose().pushMatrix();
        g.pose().translate(0, slideY);

        if (selectedCategory == Category.FRIENDS) {
            renderFriendsTab(g, contentX, contentY + 26, contentW, contentH - 26, mouseX, mouseY, accent, cardBg, outline);
        } else if (selectedCategory == Category.SETTINGS) {
            renderSettingsTab(g, contentX, contentY + 26, contentW, mouseX, mouseY, accent, cardBg, outline);
        } else {
            renderModulesTab(g, contentX, contentY + 26, contentW, contentH - 26, mouseX, mouseY, accent, cardBg, outline);
        }

        g.pose().popMatrix();
        g.disableScissor();

        g.pose().popMatrix();

        // Рендер виджетов (EditBox для ника друга)
        if (friendNameBox != null) {
            friendNameBox.setVisible(selectedCategory == Category.FRIENDS);
        }
        super.extractRenderState(g, mouseX, mouseY, partialTick);
    }

    private void renderModulesTab(GuiGraphicsExtractor g, int x, int y, int w, int h,
                                  int mouseX, int mouseY, int accent, int cardBg, int outline) {
        List<ModuleEntry> list = new ArrayList<>();
        for (ModuleEntry m : MODULES.values()) {
            if (m.category == selectedCategory) {
                list.add(m);
            }
        }

        int cardH = 42;
        int gap = 6;
        int totalH = list.size() * (cardH + gap);
        int maxScroll = Math.max(0, totalH - h + 6);
        targetScroll = Mth.clamp(targetScroll, -maxScroll, 0);

        int drawY = y + Math.round(scrollOffset);
        for (ModuleEntry mod : list) {
            mod.toggleAnim = Mth.lerp(0.22f, mod.toggleAnim, mod.enabled ? 1.0f : 0.0f);

            boolean hovered = mouseX >= x + 4 && mouseX <= x + w - 4
                    && mouseY >= drawY && mouseY <= drawY + cardH
                    && mouseY >= y && mouseY <= y + h;

            g.fill(x + 4, drawY, x + w - 4, drawY + cardH, hovered ? 0xEE1B1B29 : cardBg);
            drawOutline(g, x + 4, drawY, w - 8, cardH, mod.enabled ? applyAlpha(accent, 0x88) : 0x28FFFFFF);

            // Название и описание модуля
            g.text(this.font, Component.literal(mod.name), x + 14, drawY + 9, mod.enabled ? 0xFFFFFFFF : 0xFFD0D0DE, true);
            g.text(this.font, Component.literal(mod.description), x + 14, drawY + 23, 0xFF8A8AA0, false);

            // Тумблер справа
            int swW = 32;
            int swH = 16;
            int swX = x + w - swW - 16;
            int swY = drawY + (cardH - swH) / 2;

            int trackColor = mod.enabled ? applyAlpha(accent, 0xAA) : 0xFF2A2A3A;
            g.fill(swX, swY, swX + swW, swY + swH, trackColor);
            drawOutline(g, swX, swY, swW, swH, mod.enabled ? accent : 0x44FFFFFF);

            int knobX = swX + 2 + Math.round(mod.toggleAnim * (swW - swH));
            g.fill(knobX, swY + 2, knobX + swH - 4, swY + swH - 2, 0xFFFFFFFF);

            drawY += cardH + gap;
        }
    }

    private void renderSettingsTab(GuiGraphicsExtractor g, int x, int y, int w,
                                   int mouseX, int mouseY, int accent, int cardBg, int outline) {
        // Карточка выбора цветовой темы
        int boxH = 54;
        g.fill(x + 4, y, x + w - 4, y + boxH, cardBg);
        drawOutline(g, x + 4, y, w - 8, boxH, outline);

        g.text(this.font, Component.literal("Цветовая тема интерфейса"), x + 14, y + 10, 0xFFFFFFFF, true);
        g.text(this.font, Component.literal("Применяется к ClickGUI и всем HUD-элементам"), x + 14, y + 24, 0xFF8A8AA0, false);

        int btnW = 112;
        int btnH = 22;
        int btnX = x + w - btnW - 14;
        int btnY = y + (boxH - btnH) / 2;
        boolean hoverTheme = mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH;

        g.fill(btnX, btnY, btnX + btnW, btnY + btnH, hoverTheme ? applyAlpha(accent, 0x55) : applyAlpha(accent, 0x33));
        drawOutline(g, btnX, btnY, btnW, btnH, accent);
        String themeName = getCurrentThemeName();
        int textW = this.font.width(themeName);
        g.text(this.font, Component.literal(themeName), btnX + (btnW - textW) / 2, btnY + 7, 0xFFFFFFFF, true);

        // Карточка быстрого перехода в редактор HUD
        int editY = y + boxH + 8;
        int editH = 46;
        g.fill(x + 4, editY, x + w - 4, editY + editH, cardBg);
        drawOutline(g, x + 4, editY, w - 8, editH, 0x28FFFFFF);

        g.text(this.font, Component.literal("Позиции и масштаб HUD"), x + 14, editY + 9, 0xFFFFFFFF, true);
        g.text(this.font, Component.literal("Перетаскивание ЛКМ и изменение размера колёсиком"), x + 14, editY + 23, 0xFF8A8AA0, false);

        int openBtnW = 90;
        int openBtnX = x + w - openBtnW - 14;
        int openBtnY = editY + (editH - btnH) / 2;
        boolean hoverEdit = mouseX >= openBtnX && mouseX <= openBtnX + openBtnW && mouseY >= openBtnY && mouseY <= openBtnY + btnH;

        g.fill(openBtnX, openBtnY, openBtnX + openBtnW, openBtnY + btnH, hoverEdit ? 0x33FFFFFF : 0x1FFFFFFF);
        drawOutline(g, openBtnX, openBtnY, openBtnW, btnH, accent);
        String openLabel = "Открыть Edit";
        g.text(this.font, Component.literal(openLabel), openBtnX + (openBtnW - this.font.width(openLabel)) / 2, openBtnY + 7, 0xFFFFFFFF, true);
    }
    private void renderFriendsTab(GuiGraphicsExtractor g, int x, int y, int w, int h,
                                  int mouseX, int mouseY, int accent, int cardBg, int outline) {
        // 1. Блок Client Sync + форма добавления друга
        int topBoxH = 62;
        g.fill(x + 4, y, x + w - 4, y + topBoxH, cardBg);
        drawOutline(g, x + 4, y, w - 8, topBoxH, outline);

        // Тумблер Client Sync
        g.text(this.font, Component.literal("Client Sync"), x + 12, y + 8, 0xFFFFFFFF, true);
        g.text(this.font, Component.literal("Зелёная броня друзей и HUD"), x + 80, y + 8, 0xFF8A8AA0, false);

        int swW = 30;
        int swH = 14;
        int swX = x + w - swW - 14;
        int swY = y + 6;
        boolean syncOn = FriendSyncManager.syncEnabled;
        g.fill(swX, swY, swX + swW, swY + swH, syncOn ? applyAlpha(accent, 0xAA) : 0xFF2A2A3A);
        drawOutline(g, swX, swY, swW, swH, syncOn ? accent : 0x44FFFFFF);
        int knobX = syncOn ? (swX + swW - swH + 2) : (swX + 2);
        g.fill(knobX, swY + 2, knobX + swH - 4, swY + swH - 2, 0xFFFFFFFF);

        // Позиционируем EditBox
        if (friendNameBox != null) {
            friendNameBox.setX(x + 12);
            friendNameBox.setY(y + 28);
            friendNameBox.setWidth(w - 94);
        }

        // Кнопка "Добавить" справа от EditBox
        int addW = 70;
        int addH = 20;
        int addX = x + w - addW - 12;
        int addY = y + 28;
        boolean hoverAdd = mouseX >= addX && mouseX <= addX + addW && mouseY >= addY && mouseY <= addY + addH;

        g.fill(addX, addY, addX + addW, addY + addH, hoverAdd ? applyAlpha(accent, 0x66) : applyAlpha(accent, 0x3A));
        drawOutline(g, addX, addY, addW, addH, accent);
        String addLabel = "+ Добавить";
        g.text(this.font, Component.literal(addLabel), addX + (addW - this.font.width(addLabel)) / 2, addY + 6, 0xFFFFFFFF, true);

        // 2. Список друзей со скроллом
        int listTop = y + topBoxH + 8;
        int listH = h - topBoxH - 8;
        List<String> friends = new ArrayList<>(FriendSyncManager.FRIENDS);

        if (friends.isEmpty()) {
            g.text(this.font, Component.literal("Список друзей пуст. Введите ник выше."), x + 12, listTop + 12, 0xFF7A7A90, false);
            return;
        }

        int itemH = 54;
        int gap = 6;
        int totalH = friends.size() * (itemH + gap);
        int maxScroll = Math.max(0, totalH - listH + 4);
        targetScroll = Mth.clamp(targetScroll, -maxScroll, 0);

        g.enableScissor(x, listTop, x + w, listTop + listH);
        int drawY = listTop + Math.round(scrollOffset);

        Minecraft mc = Minecraft.getInstance();
        for (String friendName : friends) {
            g.fill(x + 4, drawY, x + w - 4, drawY + itemH, cardBg);
            drawOutline(g, x + 4, drawY, w - 8, itemH, 0x2EFFFFFF);

            Player targetPlayer = findPlayerByName(mc, friendName);
            boolean isOnline = isPlayerOnline(mc, friendName);

            // Ник и статус
            g.text(this.font, Component.literal(friendName), x + 12, drawY + 7, 0xFFFFFFFF, true);
            int nameW = this.font.width(friendName);

            String statusText;
            int statusColor;
            if (targetPlayer != null) {
                int dist = Math.round(mc.player != null ? mc.player.distanceTo(targetPlayer) : 0);
                statusText = "● Рядом (" + dist + "m)";
                statusColor = 0xFF22C55E;
            } else if (isOnline) {
                statusText = "● Далеко (в сети)";
                statusColor = 0xFFF59E0B;
            } else {
                statusText = "● Не в сети";
                statusColor = 0xFF71717A;
            }
            g.text(this.font, Component.literal(statusText), x + 18 + nameW, drawY + 7, statusColor, false);

            // Кнопка удаления [x]
            int delSize = 14;
            int delX = x + w - delSize - 10;
            int delY = drawY + 6;
            boolean hoverDel = mouseX >= delX && mouseX <= delX + delSize && mouseY >= delY && mouseY <= delY + delSize;
            g.fill(delX, delY, delX + delSize, delY + delSize, hoverDel ? 0x88EF4444 : 0x33EF4444);
            g.text(this.font, Component.literal("x"), delX + 4, delY + 3, 0xFFFFFFFF, false);

            // HP, координаты, броня + обе руки с количеством
            if (targetPlayer != null) {
                int hp = Math.round(targetPlayer.getHealth() + targetPlayer.getAbsorptionAmount());
                String info = String.format("HP: %d  |  XYZ: %d, %d, %d",
                        hp,
                        targetPlayer.getBlockX(),
                        targetPlayer.getBlockY(),
                        targetPlayer.getBlockZ());
                g.text(this.font, Component.literal(info), x + 12, drawY + 21, 0xFFB0B0C8, false);

                ItemStack[] gear = new ItemStack[]{
                        targetPlayer.getItemBySlot(EquipmentSlot.HEAD),
                        targetPlayer.getItemBySlot(EquipmentSlot.CHEST),
                        targetPlayer.getItemBySlot(EquipmentSlot.LEGS),
                        targetPlayer.getItemBySlot(EquipmentSlot.FEET),
                        targetPlayer.getMainHandItem(),
                        targetPlayer.getOffhandItem()
                };

                int slotX = x + 12;
                int slotY = drawY + 34;
                for (ItemStack stack : gear) {
                    g.fill(slotX, slotY, slotX + 16, slotY + 16, 0x26FFFFFF);
                    if (!stack.isEmpty()) {
                        g.item(stack, slotX, slotY);
                        g.itemDecorations(this.font, stack, slotX, slotY);
                    }
                    slotX += 19;
                }
            } else {
                g.text(this.font, Component.literal("Инвентарь и координаты доступны в радиусе прорисовки"), x + 12, drawY + 28, 0xFF6E6E85, false);
            }

            drawY += itemH + gap;
        }
        g.disableScissor();
    }

    private void addFriendFromInput() {
        if (friendNameBox == null) return;
        String raw = friendNameBox.getValue().trim();
        if (!raw.isEmpty()) {
            FriendSyncManager.addFriend(raw);
            friendNameBox.setValue("");
            playGuiSound(TemplateModClient.GUI_POP);
        }
    }

    private Player findPlayerByName(Minecraft mc, String name) {
        if (mc.level == null) return null;
        for (Player p : mc.level.players()) {
            if (p.getName().getString().equalsIgnoreCase(name)) {
                return p;
            }
        }
        return null;
    }

    private boolean isPlayerOnline(Minecraft mc, String name) {
        if (mc.getConnection() == null) return false;
        for (PlayerInfo info : mc.getConnection().getOnlinePlayers()) {
            if (info.getProfile().name().equalsIgnoreCase(name)) {
                return true;
            }
        }
        return false;
    }
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();

        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            int guiW = 460;
            int guiH = 290;
            int left = (this.width - guiW) / 2;
            int top = (this.height - guiH) / 2;
            int sidebarW = 112;

            // Клик по вкладкам сайдбара
            Category[] categories = Category.values();
            for (int i = 0; i < categories.length; i++) {
                int itemY = top + 44 + i * 27;
                if (mouseX >= left + 8 && mouseX <= left + sidebarW - 8
                        && mouseY >= itemY && mouseY <= itemY + 22) {
                    switchCategory(categories[i]);
                    return true;
                }
            }

            int contentX = left + sidebarW + 10;
            int contentY = top + 12;
            int contentW = guiW - sidebarW - 20;
            int contentH = guiH - 24;
            int bodyY = contentY + 26;

            // Обработка кликов внутри вкладок
            if (selectedCategory == Category.SETTINGS) {
                int boxH = 54;
                int btnW = 112;
                int btnH = 22;
                int btnX = contentX + contentW - btnW - 14;
                int btnY = bodyY + (boxH - btnH) / 2;
                if (mouseX >= btnX && mouseX <= btnX + btnW && mouseY >= btnY && mouseY <= btnY + btnH) {
                    currentThemeIndex = (currentThemeIndex + 1) % 4;
                    playGuiSound(TemplateModClient.GUI_SWITCH);
                    return true;
                }

                int editY = bodyY + boxH + 8;
                int editH = 46;
                int openBtnW = 90;
                int openBtnX = contentX + contentW - openBtnW - 14;
                int openBtnY = editY + (editH - btnH) / 2;
                if (mouseX >= openBtnX && mouseX <= openBtnX + openBtnW && mouseY >= openBtnY && mouseY <= openBtnY + btnH) {
                    switchCategory(Category.EDIT);
                    return true;
                }
            } else if (selectedCategory == Category.FRIENDS) {
                // Тумблер Client Sync
                int swW = 30;
                int swH = 14;
                int swX = contentX + contentW - swW - 14;
                int swY = bodyY + 6;
                if (mouseX >= swX && mouseX <= swX + swW && mouseY >= swY && mouseY <= swY + swH) {
                    FriendSyncManager.syncEnabled = !FriendSyncManager.syncEnabled;
                    playGuiSound(TemplateModClient.GUI_SWITCH);
                    return true;
                }

                // Кнопка "+ Добавить"
                int addW = 70;
                int addH = 20;
                int addX = contentX + contentW - addW - 12;
                int addY = bodyY + 28;
                if (mouseX >= addX && mouseX <= addX + addW && mouseY >= addY && mouseY <= addY + addH) {
                    addFriendFromInput();
                    return true;
                }

                // Кнопки удаления друзей [x]
                int listTop = bodyY + 70;
                int listH = contentH - 96;
                if (mouseY >= listTop && mouseY <= listTop + listH) {
                    List<String> friends = new ArrayList<>(FriendSyncManager.FRIENDS);
                    int itemH = 54;
                    int gap = 6;
                    int drawY = listTop + Math.round(scrollOffset);
                    for (String friendName : friends) {
                        int delSize = 14;
                        int delX = contentX + contentW - delSize - 10;
                        int delY = drawY + 6;
                        if (mouseX >= delX && mouseX <= delX + delSize && mouseY >= delY && mouseY <= delY + delSize) {
                            FriendSyncManager.removeFriend(friendName);
                            playGuiSound(TemplateModClient.GUI_SOFT_CLICK);
                            return true;
                        }
                        drawY += itemH + gap;
                    }
                }
            } else {
                // Клик по карточкам модулей
                int listH = contentH - 26;
                if (mouseY >= bodyY && mouseY <= bodyY + listH) {
                    int cardH = 42;
                    int gap = 6;
                    int drawY = bodyY + Math.round(scrollOffset);
                    for (ModuleEntry mod : MODULES.values()) {
                        if (mod.category != selectedCategory) continue;
                        if (mouseX >= contentX + 4 && mouseX <= contentX + contentW - 4
                                && mouseY >= drawY && mouseY <= drawY + cardH) {
                            mod.enabled = !mod.enabled;
                            playGuiSound(TemplateModClient.GUI_SWITCH);
                            return true;
                        }
                        drawY += cardH + gap;
                    }
                }
            }
        }

        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        targetScroll += (float) (scrollY * 22.0);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (selectedCategory == Category.FRIENDS && friendNameBox != null && friendNameBox.isFocused()) {
            if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
                addFriendFromInput();
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        if (selectedCategory == Category.FRIENDS && friendNameBox != null && friendNameBox.isFocused()) {
            return friendNameBox.charTyped(event);
        }
        return super.charTyped(event);
    }

    @Override
    public void onClose() {
        playGuiSound(TemplateModClient.GUI_GLASS);
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private void drawOutline(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y + 1, x + 1, y + h - 1, color);
        g.fill(x + w - 1, y + 1, x + w, y + h - 1, color);
    }

    private int applyAlpha(int argb, int alpha) {
        return (argb & 0x00FFFFFF) | ((alpha & 0xFF) << 24);
    }
}
