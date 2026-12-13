package com.example.client;

import com.example.client.config.PveBotConfig;
import com.example.client.pve.PveBotManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.platform.InputConstants;

public class TemplateModClient implements ClientModInitializer {
    
    @Override
    public void onInitializeClient() {
        // 1. ПЕРЕХВАТЧИК КОМАНД (Работает и для чата, и для команд с /)
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> !handleCommand(message));
        ClientSendMessageEvents.ALLOW_COMMAND.register(command -> !handleCommand(command));

        // 2. СЛУШАТЕЛЬ ЖЕЛТЫХ СООБЩЕНИЙ
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            String text = message.getString();
            if (text.contains("У вас купили") || text.contains("У Вас купили")) {
                PveBotConfig.itemBought = true;
            }
            if (text.contains("Предметы успешно перевыставлены")) {
                PveBotConfig.itemsRelisted = true;
            }
        });

        // 3. БИНД "C" ДЛЯ ДАМПА GUI
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            ScreenKeyboardEvents.allowKeyPress(screen).register((scr, event) -> {
                if (event.key() == InputConstants.KEY_C) {
                    dumpSlotsToClipboard();
                    return false;
                }
                return true;
            });
        });
    }

    private static boolean handleCommand(String msg) {
        msg = msg.trim();
        if (msg.startsWith("/")) msg = msg.substring(1); // Убираем слэш, если есть
        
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

    private static void dumpSlotsToClipboard() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.containerMenu == null) return;
        
        StringBuilder sb = new StringBuilder();
        sb.append("=== GUI DUMP ===\n");
        
        int size = mc.player.containerMenu.slots.size();
        for (int i = 0; i < size; i++) {
            ItemStack stack = mc.player.containerMenu.getSlot(i).getItem();
            if (!stack.isEmpty()) {
                sb.append("Slot ").append(i).append(": ")
                  .append(stack.getCount()).append("x ")
                  .append(stack.getItem().toString()).append("\n");
                try {
                    sb.append("  Components: ").append(stack.getComponents().toString()).append("\n");
                } catch (Throwable t) {
                    sb.append("  Components: [ERROR PARSING]\n");
                }
            }
        }
        
        String result = sb.toString();
        if (result.length() > 50000) {
            result = result.substring(0, 50000) + "\n... [TRUNCATED DUE TO SIZE] ...";
        }
        
        mc.keyboardHandler.setClipboard(result);
        mc.player.sendSystemMessage(Component.literal("§a[DEBUG] Дамп скопирован в буфер (Слотов: " + size + ")"));
    }
}
