package com.example.client;

import com.example.client.modules.AimBot;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class HudRenderer {

    // Координаты для Аимбот HUD (можно будет менять)
    public static float aimBotHudX = 10;
    public static float aimBotHudY = 10;
    private static float aimBotHudAlpha = 0f; // 0 - скрыт, 1 - показан

    public static void register() {
        HudElementRegistry.attachElementBefore(
            VanillaHudElements.CHAT,
            Identifier.fromNamespaceAndPath("nosuf", "hud_overlay"),
            HudRenderer::render
        );
    }

    // Вызывается каждый тик из TemplateModClient
    public static void tickAnimations() {
        if (AimBot.enabled) {
            aimBotHudAlpha = Math.min(1f, aimBotHudAlpha + 0.05f); // Плавное появление
        } else {
            aimBotHudAlpha = Math.max(0f, aimBotHudAlpha - 0.05f); // Плавное исчезновение
        }
    }

    private static void render(GuiGraphicsExtractor g, DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null) return;
        if (client.gui.screen() instanceof HudEditScreen) return;

        // Watermark (FPS + Лого)
        if (ClickGuiScreen.isModuleEnabled("Watermark")) {
            renderWatermark(g, client.font, FriendSyncManager.HUD_ELEMENTS.get("Watermark"), client.getFps());
        }

        // AimBot HUD
        if (ClickGuiScreen.isModuleEnabled("AimBotHUD") && aimBotHudAlpha > 0.01f) {
            renderAimBotHud(g, client.font);
        }

        // Друзья (HUD и стрелка)
        AbstractClientPlayer friend = FriendSyncManager.findTrackedFriend(client);
        if (friend != null) {
            if (ClickGuiScreen.isModuleEnabled("FriendHUD")) {
                renderFriendHud(g, client.font, FriendSyncManager.HUD_ELEMENTS.get("FriendHUD"), client, friend);
            }
            if (ClickGuiScreen.isModuleEnabled("FriendArrow")) {
                double dx = friend.getX() - client.player.getX();
                double dz = friend.getZ() - client.player.getZ();
                double targetYaw = Math.toDegrees(Math.atan2(dz, dx)) - 90.0;
                float relAngle = (float) Math.toRadians(targetYaw - client.player.getYRot());
                int dist = (int) Math.round(client.player.distanceTo(friend));
                renderFriendArrow(g, client.font, FriendSyncManager.HUD_ELEMENTS.get("FriendArrow"), relAngle, dist);
            }
        }
    }

    // Превью для редактора HUD (если используется HudEditScreen)
    public static void renderElementPreview(GuiGraphicsExtractor g, Font font, FriendSyncManager.HudElementConfig cfg) {
        switch (cfg.id) {
            case "Watermark" -> renderWatermark(g, font, cfg, 144);
            case "AimBotHUD" -> renderAimBotHudPreview(g, font);
            case "FriendHUD" -> renderFriendHudPreview(g, font, cfg);
            case "FriendArrow" -> renderFriendArrow(g, font, cfg, 0f, 42);
        }
    }

    // === ОТРИСОВКА АИМБОТА ===
    private static void renderAimBotHud(GuiGraphicsExtractor g, Font font) {
        int alphaInt = (int)(aimBotHudAlpha * 255);
        if (alphaInt <= 5) return;
        
        int bg = (alphaInt << 24) | (ClickGuiScreen.getCurrentCardBgColor() & 0x00FFFFFF);
        int outline = (alphaInt << 24) | (ClickGuiScreen.getCurrentOutlineColor() & 0x00FFFFFF);
        int accent = (alphaInt << 24) | (ClickGuiScreen.getCurrentAccentColor() & 0x00FFFFFF);
        
        String text = "AimBot ON";
        int w = font.width(text) + 20;
        int h = 16;
        
        drawRoundedRect(g, aimBotHudX, aimBotHudY, w, h, 5, bg);
        drawRoundedOutline(g, aimBotHudX, aimBotHudY, w, h, 5, outline);
        
        g.text(font, Component.literal(text), (int)aimBotHudX + 10, (int)aimBotHudY + 4, accent, false);
    }

    private static void renderAimBotHudPreview(GuiGraphicsExtractor g, Font font) {
        String text = "AimBot ON";
        int w = font.width(text) + 20;
        int h = 16;
        int bg = ClickGuiScreen.getCurrentCardBgColor();
        int outline = ClickGuiScreen.getCurrentOutlineColor();
        int accent = ClickGuiScreen.getCurrentAccentColor();
        
        drawRoundedRect(g, aimBotHudX, aimBotHudY, w, h, 5, bg);
        drawRoundedOutline(g, aimBotHudX, aimBotHudY, w, h, 5, outline);
        g.text(font, Component.literal(text), (int)aimBotHudX + 10, (int)aimBotHudY + 4, accent, false);
    }

    // === WATERMARK ===
    private static void renderWatermark(GuiGraphicsExtractor g, Font font, FriendSyncManager.HudElementConfig cfg, int fps) {
        int bg = ClickGuiScreen.getCurrentCardBgColor();
        int outline = ClickGuiScreen.getCurrentOutlineColor();
        int accent = ClickGuiScreen.getCurrentAccentColor();

        g.pose().pushMatrix();
        g.pose().translate(cfg.x, cfg.y);
        g.pose().scale(cfg.scale, cfg.scale);

        drawPanel(g, 0, 0, cfg.baseWidth, cfg.baseHeight, bg, outline);
        g.text(font, Component.literal("✦"), 6, 5, accent, false);
        g.text(font, Component.literal("Nosuf | " + fps + " FPS"), 16, 5, 0xFFFFFFFF, false);

        g.pose().popMatrix();
    }

    // === ДРУЗЬЯ ===
    private static void renderFriendHud(GuiGraphicsExtractor g, Font font, FriendSyncManager.HudElementConfig cfg, Minecraft client, AbstractClientPlayer friend) {
        int bg = ClickGuiScreen.getCurrentCardBgColor();
        int outline = ClickGuiScreen.getCurrentOutlineColor();
        int accent = ClickGuiScreen.getCurrentAccentColor();

        g.pose().pushMatrix();
        g.pose().translate(cfg.x, cfg.y);
        g.pose().scale(cfg.scale, cfg.scale);

        drawPanel(g, 0, 0, cfg.baseWidth, cfg.baseHeight, bg, outline);

        int dist = (int) Math.round(client.player.distanceTo(friend));
        g.text(font, Component.literal("✦ " + friend.getName().getString()), 7, 6, accent, false);
        String distText = dist + "m";
        g.text(font, Component.literal(distText), cfg.baseWidth - font.width(distText) - 7, 6, 0xFFA1A1AA, false);

        float hp = friend.getHealth();
        float maxHp = Math.max(1f, friend.getMaxHealth());
        float abs = friend.getAbsorptionAmount();
        float ratio = Math.max(0f, Math.min(1f, hp / maxHp));

        int barW = cfg.baseWidth - 14;
        g.fill(7, 18, 7 + barW, 23, 0x66000000);
        g.fill(7, 18, 7 + (int) (barW * ratio), 23, accent);
        if (abs > 0) {
            float absRatio = Math.min(1f, abs / maxHp);
            g.fill(7, 21, 7 + (int) (barW * absRatio), 23, 0xFFEAB308);
        }

        EquipmentSlot[] slots = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET,
            EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
        };
        int ix = 7;
        int iy = 27;
        for (EquipmentSlot slot : slots) {
            ItemStack stack = friend.getItemBySlot(slot);
            if (!stack.isEmpty()) {
                g.item(stack, ix, iy);
                g.itemDecorations(font, stack, ix, iy);
            } else {
                g.fill(ix + 2, iy + 2, ix + 14, iy + 14, 0x22FFFFFF);
            }
            ix += 24;
        }

        String infoLine = String.format("HP: %.1f | XYZ: %d %d %d", hp + abs, (int) friend.getX(), (int) friend.getY(), (int) friend.getZ());
        g.text(font, Component.literal(infoLine), 7, 50, 0xFFD4D4D8, false);

        g.pose().popMatrix();
    }

    private static void renderFriendHudPreview(GuiGraphicsExtractor g, Font font, FriendSyncManager.HudElementConfig cfg) {
        int bg = ClickGuiScreen.getCurrentCardBgColor();
        int outline = ClickGuiScreen.getCurrentOutlineColor();
        int accent = ClickGuiScreen.getCurrentAccentColor();

        g.pose().pushMatrix();
        g.pose().translate(cfg.x, cfg.y);
        g.pose().scale(cfg.scale, cfg.scale);

        drawPanel(g, 0, 0, cfg.baseWidth, cfg.baseHeight, bg, outline);
        g.text(font, Component.literal("✦ Teammate"), 7, 6, accent, false);
        g.text(font, Component.literal("34m"), cfg.baseWidth - font.width("34m") - 7, 6, 0xFFA1A1AA, false);

        int barW = cfg.baseWidth - 14;
        g.fill(7, 18, 7 + barW, 23, 0x66000000);
        g.fill(7, 18, 7 + (int) (barW * 0.85f), 23, accent);

        ItemStack[] demo = {
            new ItemStack(Items.NETHERITE_HELMET),
            new ItemStack(Items.NETHERITE_CHESTPLATE),
            new ItemStack(Items.NETHERITE_LEGGINGS),
            new ItemStack(Items.NETHERITE_BOOTS),
            new ItemStack(Items.GOLDEN_APPLE, 32),
            new ItemStack(Items.TOTEM_OF_UNDYING)
        };
        int ix = 7;
        for (ItemStack st : demo) {
            g.item(st, ix, 27);
            g.itemDecorations(font, st, ix, 27);
            ix += 24;
        }
        g.text(font, Component.literal("HP: 17.0 | XYZ: 120 64 -85"), 7, 50, 0xFFD4D4D8, false);

        g.pose().popMatrix();
    }

    private static void renderFriendArrow(GuiGraphicsExtractor g, Font font, FriendSyncManager.HudElementConfig cfg, float relAngleRad, int dist) {
        int accent = ClickGuiScreen.getCurrentAccentColor();

        g.pose().pushMatrix();
        g.pose().translate(cfg.x, cfg.y);
        g.pose().scale(cfg.scale, cfg.scale);

        g.pose().pushMatrix();
        g.pose().translate(19f, 16f);
        g.pose().rotate(relAngleRad);

        g.fill(-1, -11, 1, -8, accent);
        g.fill(-2, -8,  2, -5, accent);
        g.fill(-4, -5,  4, -2, accent);
        g.fill(-6, -2,  6,  1, accent);
        g.fill(-8,  1,  8,  3, accent);
        g.fill(-4,  3, -1,  6, accent);
        g.fill( 1,  3,  4,  6, accent);
        g.fill(-2, -3,  2,  1, 0xFFFFFFFF);
        g.pose().popMatrix();

        String dText = dist + "m";
        g.text(font, Component.literal(dText), (cfg.baseWidth - font.width(dText)) / 2, 32, 0xFFFFFFFF, true);

        g.pose().popMatrix();
    }

    private static void drawPanel(GuiGraphicsExtractor g, int x, int y, int w, int h, int bg, int outline) {
        g.fill(x, y, x + w, y + h, bg);
        g.fill(x, y, x + w, y + 1, outline);
        g.fill(x, y + h - 1, x + w, y + h, outline);
        g.fill(x, y, x + 1, y + h, outline);
        g.fill(x + w - 1, y, x + w, y + h, outline);
    }

    // Хелперы для закругленных углов
    private static void drawRoundedRect(GuiGraphicsExtractor g, float x, float y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w / 2, h / 2));
        if (r <= 0) { g.fill((int)x, (int)y, (int)x + w, (int)y + h, color); return; }
        g.fill((int)x, (int)y + r, (int)x + w, (int)y + h - r, color);
        for (int i = 0; i < r; i++) {
            float dy = r - i - 0.5f;
            int dx = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            g.fill((int)x + dx, (int)y + i, (int)x + w - dx, (int)y + i + 1, color);
            g.fill((int)x + dx, (int)y + h - 1 - i, (int)x + w - dx, (int)y + h - i, color);
        }
    }

    private static void drawRoundedOutline(GuiGraphicsExtractor g, float x, float y, int w, int h, int r, int color) {
        r = Math.min(r, Math.min(w / 2, h / 2));
        if (r <= 0) {
            g.fill((int)x, (int)y, (int)x + w, (int)y + 1, color);
            g.fill((int)x, (int)y + h - 1, (int)x + w, (int)y + h, color);
            g.fill((int)x, (int)y, (int)x + 1, (int)y + h, color);
            g.fill((int)x + w - 1, (int)y, (int)x + w, (int)y + h, color);
            return;
        }
        g.fill((int)x + r, (int)y, (int)x + w - r, (int)y + 1, color);
        g.fill((int)x + r, (int)y + h - 1, (int)x + w - r, (int)y + h, color);
        g.fill((int)x, (int)y + r, (int)x + 1, (int)y + h - r, color);
        g.fill((int)x + w - 1, (int)y + r, (int)x + w, (int)y + h - r, color);

        int prevDx = r;
        for (int i = 0; i < r; i++) {
            float dy = r - i - 0.5f;
            int dx = (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
            int span = Math.max(1, prevDx - dx);
            g.fill((int)x + dx, (int)y + i, (int)x + dx + span, (int)y + i + 1, color);
            g.fill((int)x + w - dx - span, (int)y + i, (int)x + w - dx, (int)y + i + 1, color);
            g.fill((int)x + dx, (int)y + h - 1 - i, (int)x + dx + span, (int)y + h - i, color);
            g.fill((int)x + w - dx - span, (int)y + h - 1 - i, (int)x + w - dx, (int)y + h - i, color);
            prevDx = dx;
        }
    }
}
