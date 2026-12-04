package com.example.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

public class ClickGuiScreen extends Screen {
    // Позиция и масштаб сохраняются между открытиями меню
    private static double guiX = -1;
    private static double guiY = -1;
    private static float guiScale = 1.0f;

    private boolean dragging = false;
    private double dragOffsetX, dragOffsetY;

    private Category selectedCategory = Category.COMBAT;
    private String searchQuery = "";
    private final List<ModuleItem> modules = new ArrayList<>();

    public enum Category {
        COMBAT("Combat"),
        MOVEMENT("Movement"),
        RENDER("Render"),
        HUD("Hud");

        public final String title;
        Category(String title) { this.title = title; }
    }

    public static class ModuleItem {
        public final String name;
        public final String desc;
        public final Category category;
        public boolean enabled;

        public ModuleItem(String name, String desc, Category category, boolean enabled) {
            this.name = name;
            this.desc = desc;
            this.category = category;
            this.enabled = enabled;
        }
    }

    public ClickGuiScreen() {
        super(Component.literal("Nosuf ClickGUI"));
        if (modules.isEmpty()) {
            // Примеры модулей как на скриншоте
            modules.add(new ModuleItem("TargetHUD", "Отображает здоровье и броню цели в бою", Category.COMBAT, true));
            modules.add(new ModuleItem("PlayerESP", "Красивая обводка и подсветка игроков", Category.COMBAT, false));
            modules.add(new ModuleItem("Sprint", "Автоматический бег при движении вперед", Category.MOVEMENT, true));
            modules.add(new ModuleItem("NoRender", "Отключает лишние частицы и тряску для FPS", Category.RENDER, true));
            modules.add(new ModuleItem("FullBright", "Максимальная яркость в темноте и пещерах", Category.RENDER, false));
            modules.add(new ModuleItem("Watermark", "Плашка с FPS и названием в углу экрана", Category.HUD, true));
        }
    }

    @Override
    protected void init() {
        int baseW = 460;
        int baseH = 260;
        if (guiX == -1 || guiY == -1) {
            guiX = (this.width - baseW * guiScale) / 2.0;
            guiY = (this.height - baseH * guiScale) / 2.0;
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        // Легкое затемнение фона
        graphics.fill(0, 0, this.width, this.height, 0x66000000);

        graphics.pose().pushMatrix();
        graphics.pose().translate((float) guiX, (float) guiY);
        graphics.pose().scale(guiScale, guiScale);

        int w = 460;
        int h = 260;
        int sidebarW = 115;

        // 1. Основная подложка и левая панель (темный стиль как в Neokeep)
        graphics.fill(0, 0, w, h, 0xF0141416);
        graphics.fill(0, 0, sidebarW, h, 0xFF101012);
        // Разделители
        graphics.fill(sidebarW, 0, sidebarW + 1, h, 0xFF26262B);
        graphics.fill(sidebarW + 1, 32, w, 33, 0xFF26262B);

        // 2. Логотип слева сверху
        graphics.text(this.font, Component.literal("§c✦ §fNosuf"), 14, 12, 0xFFFFFFFF);

        // 3. Категории слева
        int catY = 44;
        for (Category cat : Category.values()) {
            boolean active = (cat == selectedCategory);
            if (active) {
                graphics.fill(8, catY - 4, sidebarW - 8, catY + 14, 0x33E04F5F);
                graphics.fill(8, catY - 4, 10, catY + 14, 0xFFE04F5F);
            }
            int color = active ? 0xFFE04F5F : 0xFF9A9AA2;
            graphics.text(this.font, Component.literal(cat.title), 18, catY + 1, color);
            catY += 24;
        }

        // 4. Строка поиска и кнопки масштаба в шапке
        graphics.fill(sidebarW + 10, 7, w - 75, 25, 0xFF1C1C20);
        String searchText = searchQuery.isEmpty() ? "§7Search..." : "§f" + searchQuery;
        graphics.text(this.font, Component.literal(searchText), sidebarW + 16, 12, 0xFFFFFFFF);

        // Кнопки масштаба [-] 1.0x [+]
        graphics.fill(w - 68, 7, w - 52, 25, 0xFF1E1E24);
        graphics.text(this.font, Component.literal("-"), w - 62, 12, 0xFFFFFFFF);

        String scaleStr = String.format("%.1fx", guiScale);
        graphics.text(this.font, Component.literal(scaleStr), w - 49, 12, 0xFFAAAAAA);

        graphics.fill(w - 24, 7, w - 8, 25, 0xFF1E1E24);
        graphics.text(this.font, Component.literal("+"), w - 19, 12, 0xFFFFFFFF);

        // 5. Список модулей выбранной категории
        int modY = 42;
        for (ModuleItem mod : modules) {
            if (!searchQuery.isEmpty()) {
                if (!mod.name.toLowerCase().contains(searchQuery.toLowerCase())) continue;
            } else if (mod.category != selectedCategory) {
                continue;
            }

            // Карточка модуля
            graphics.fill(sidebarW + 10, modY, w - 10, modY + 34, 0xFF19191D);
            int titleColor = mod.enabled ? 0xFFE04F5F : 0xFFE4E4E8;
            String icon = mod.enabled ? "§c◈ " : "§8◇ ";

            graphics.text(this.font, Component.literal(icon + mod.name), sidebarW + 18, modY + 6, titleColor);
            graphics.text(this.font, Component.literal("§7" + mod.desc), sidebarW + 18, modY + 19, 0xFF7A7A82);

            modY += 40;
        }

        graphics.pose().popMatrix();
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (event.button() == 0) {
            // Переводим координаты мыши в локальные координаты GUI с учетом масштаба
            double lx = (event.x() - guiX) / guiScale;
            double ly = (event.y() - guiY) / guiScale;

            int w = 460;
            int h = 260;
            int sidebarW = 115;

            if (lx >= 0 && lx <= w && ly >= 0 && ly <= h) {
                // Кнопка уменьшения масштаба [-]
                if (lx >= w - 68 && lx <= w - 52 && ly >= 7 && ly <= 25) {
                    guiScale = Math.max(0.7f, Math.round((guiScale - 0.1f) * 10f) / 10f);
                    return true;
                }
                // Кнопка увеличения масштаба [+]
                if (lx >= w - 24 && lx <= w - 8 && ly >= 7 && ly <= 25) {
                    guiScale = Math.min(1.5f, Math.round((guiScale + 0.1f) * 10f) / 10f);
                    return true;
                }

                // Клик по категориям слева
                int catY = 44;
                for (Category cat : Category.values()) {
                    if (lx >= 8 && lx <= sidebarW - 8 && ly >= catY - 4 && ly <= catY + 14) {
                        selectedCategory = cat;
                        searchQuery = "";
                        return true;
                    }
                    catY += 24;
                }

                // Клик по карточкам модулей (вкл/выкл)
                int modY = 42;
                for (ModuleItem mod : modules) {
                    if (!searchQuery.isEmpty()) {
                        if (!mod.name.toLowerCase().contains(searchQuery.toLowerCase())) continue;
                    } else if (mod.category != selectedCategory) {
                        continue;
                    }
                    if (lx >= sidebarW + 10 && lx <= w - 10 && ly >= modY && ly <= modY + 34) {
                        mod.enabled = !mod.enabled;
                        return true;
                    }
                    modY += 40;
                }

                // Начало перетаскивания окна
                dragging = true;
                dragOffsetX = event.x() - guiX;
                dragOffsetY = event.y() - guiY;
                return true;
            }
        }
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        if (dragging && event.button() == 0) {
            guiX = event.x() - dragOffsetX;
            guiY = event.y() - dragOffsetY;
            return true;
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == 0) {
            dragging = false;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        String s = event.codepointAsString();
        if (!s.isEmpty() && searchQuery.length() < 20) {
            searchQuery += s;
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        // Backspace (259) очищает поиск
        if (event.key() == 259 && !searchQuery.isEmpty()) {
            searchQuery = searchQuery.substring(0, searchQuery.length() - 1);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
