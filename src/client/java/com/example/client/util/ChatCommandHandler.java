package com.example.client.util;

import com.example.client.config.AuraConfig;
import com.example.client.config.PveBotConfig;
import com.example.client.pve.PveBotManager;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class ChatCommandHandler {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath("nosuf", "optimizator")
    );

    public static void init() {
        AuraConfig.auraBind = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.optimizator.toggle", InputConstants.Type.KEYBOARD, InputConstants.KEY_R, CATEGORY
        ));

        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String msg = message.trim();
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return true;

            // --- КОМАНДЫ ПВЕ БОТА ---
            if (msg.toLowerCase().startsWith("an") && msg.toLowerCase().contains(" craft")) {
                try {
                    PveBotConfig.craftAnarchy = Integer.parseInt(msg.substring(2, msg.indexOf(" craft")));
                    mc.player.sendSystemMessage(Component.literal("§a[PVE] Верстак на анке: " + PveBotConfig.craftAnarchy));
                } catch (Exception ignored) {}
                return false;
            }
            if (msg.toLowerCase().startsWith("an") && msg.toLowerCase().contains(" anvil")) {
                try {
                    PveBotConfig.anvilAnarchy = Integer.parseInt(msg.substring(2, msg.indexOf(" anvil")));
                    mc.player.sendSystemMessage(Component.literal("§a[PVE] Наковальня на анке: " + PveBotConfig.anvilAnarchy));
                } catch (Exception ignored) {}
                return false;
            }
            if (msg.toLowerCase().startsWith("an") && msg.toLowerCase().contains(" rezerv")) {
                try {
                    PveBotConfig.reserveAnarchy = Integer.parseInt(msg.substring(2, msg.indexOf(" rezerv")));
                    mc.player.sendSystemMessage(Component.literal("§a[PVE] Резерв на анке: " + PveBotConfig.reserveAnarchy));
                } catch (Exception ignored) {}
                return false;
            }
            if (msg.equalsIgnoreCase("bot start")) {
                PveBotManager.start();
                mc.player.sendSystemMessage(Component.literal("§a[PVE] Бот запущен!"));
                return false;
            }
            if (msg.equalsIgnoreCase("bot stop")) {
                PveBotManager.stop();
                mc.player.sendSystemMessage(Component.literal("§c[PVE] Бот остановлен."));
                return false;
            }

            return true;
        });
    }
}
