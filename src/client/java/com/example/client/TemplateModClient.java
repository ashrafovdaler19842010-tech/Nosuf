package com.example.client;

import com.example.client.config.PveBotConfig;
import com.example.client.pve.PveBotManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class TemplateModClient implements ClientModInitializer {
    
    @Override
    public void onInitializeClient() {
        // 🔥 ВОТ ЭТО БЫЛО ПОТЕРЯНО — БЕЗ ЭТОГО БОТ НЕ РАБОТАЕТ
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (PveBotManager.isRunning) {
                PveBotManager.tick();
            }
        });

        // Перехватчик команд (не отправляет их на сервер)
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> !handleCommand(message));
        ClientSendMessageEvents.ALLOW_COMMAND.register(command -> !handleCommand(command));

        // Слушатель чата для аукциона
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            String text = message.getString();
            if (text.contains("У вас купили") || text.contains("У Вас купили")) {
                PveBotConfig.itemBought = true;
            }
            if (text.contains("Предметы успешно перевыставлены")) {
                PveBotConfig.itemsRelisted = true;
            }
        });
    }

    private static boolean handleCommand(String msg) {
        msg = msg.trim();
        if (msg.startsWith("/")) msg = msg.substring(1); 
        
        Minecraft mc = Minecraft.getInstance();
        
        if (msg.startsWith("sell ")) {
            try {
                PveBotConfig.sellPrice = Integer.parseInt(msg.substring(5).trim());
                if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§a[PVE] Цена продажи: " + PveBotConfig.sellPrice));
            } catch (NumberFormatException e) {
                if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§c[PVE] Неверный формат цены!"));
            }
            return true;
        }
        if (msg.equals("bot start")) {
            PveBotManager.start();
            if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§a[PVE] Бот запущен."));
            return true;
        }
        if (msg.equals("bot stop")) {
            PveBotManager.stop();
            if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§c[PVE] Бот остановлен."));
            return true;
        }
        return false;
    }
}
