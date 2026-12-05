package com.example.client;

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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class HudRenderer {
    public static void register() {
        HudElementRegistry.attachElementBefore(
            VanillaHudElements.CHAT,
            Identifier.fromNamespaceAndPath("nosuf", "hud_overlay"),
            HudRenderer::render
        );
    }

    private static void render(GuiGraphicsExtractor g, DeltaTracker deltaTracker) {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null) return;
        if (client.gui.getScreen() instanceof HudEditScreen) return;

        if (ClickGuiScreen.isModuleEnabled("Watermark")) {
            renderWatermark(g, client.font, FriendSyncManager.HUD_ELEMENTS.get("Watermark"), client.getFps());
        }

        if (ClickGuiScreen.isModuleEnabled("TargetHUD") && client.crosshairPickEntity instanceof LivingEntity target && target != client.player) {
            renderTargetHud(g, client.font, FriendSyncManager.HUD_ELEMENTS.get("TargetHUD"),
                    target.getName().getString(), target.getHealth(), target.getMaxHealth(), target.getAbsorptionAmount());
        }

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

    public static void renderElementPreview(GuiGraphicsExtractor g, Font font, FriendSyncManager.HudElementConfig cfg) {
        switch (cfg.id) {
            case "Watermark" -> renderWatermark(g, font, cfg, 144);
            case "TargetHUD" -> renderTargetHud(g, font, cfg, "EnemyPlayer", 15.5f, 20.0f, 4.0f);
            case "FriendHUD" -> renderFriendHudPreview(g, font, cfg);
            case "FriendArrow" -> renderFriendArrow(g, font, cfg, 0f, 42);
        }
    }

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

    private static void renderTargetHud(GuiGraphicsExtractor g, Font font, FriendSyncManager.HudElementConfig cfg,
                                        String name, float hp, float maxHp, float abs) {
        int bg = ClickGuiScreen.getCurrentCardBgColor();
        int outline = ClickGuiScreen.getCurrentOutlineColor();
        int accent = ClickGuiScreen.getCurrentAccentColor();

        g.pose().pushMatrix();
        g.pose().translate(cfg.x, cfg.y);
        g.pose().scale(cfg.scale, cfg.scale);

        drawPanel(g, 0, 0, cfg.baseWidth, cfg.baseHeight, bg, outline);
        g.text(font, Component.literal("⚔ " + name), 7, 6, accent, false);

        float ratio = Math.max(0f, Math.min(1f, hp / Math.max(1f, maxHp)));
        int barW = cfg.baseWidth - 14;
        g.fill(7, 19, 7 + barW, 25, 0x66000000);
        g.fill(7, 19, 7 + (int) (barW * ratio), 25, accent);
        if (abs > 0) {
            float absRatio = Math.min(1f, abs / Math.max(1f, maxHp));
            g.fill(7, 23, 7 + (int) (barW * absRatio), 25, 0xFFEAB308);
        }

        String hpStr = String.format("%.1f / %.0f HP", hp + abs, maxHp);
        g.text(font, Component.literal(hpStr), 7, 30, 0xFFE4E4E7, false);

        g.pose().popMatrix();
    }
    private static void renderFriendHud(GuiGraphicsExtractor g, Font font, FriendSyncManager.HudElementConfig cfg,
                                        Minecraft client, AbstractClientPlayer friend) {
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

    private static void renderFriendArrow(GuiGraphicsExtractor g, Font font, FriendSyncManager.HudElementConfig cfg,
                                          float relAngleRad, int dist) {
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
}
