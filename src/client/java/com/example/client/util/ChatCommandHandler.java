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

            // Настройка цены продажи
            if (msg.toLowerCase().startsWith("sell ")) {
                try {
                    String priceStr = msg.substring(5).trim();
                    PveBotConfig.sellPrice = Integer.parseInt(priceStr);
                    mc.player.sendSystemMessage(Component.literal("§a[PVE] Цена продажи установлена: " + PveBotConfig.sellPrice));
                } catch (NumberFormatException e) {
                    mc.player.sendSystemMessage(Component.literal("§c[PVE] Ошибка: введите корректное число."));
                }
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
                return false;
            }

            return true;
        });
    }
}
