package com.example.client.util;

import com.example.client.config.PveBotConfig;
import com.example.client.pve.PveBotManager;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class ChatCommandHandler {
    public static void init() {
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String msg = message.trim();
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return true;

            // Настройка анок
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

            // Управление ботом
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
