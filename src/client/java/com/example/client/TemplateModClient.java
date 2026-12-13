package com.example.client;

import com.example.client.config.PveBotConfig;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.platform.InputConstants;

public class TemplateModClient implements ClientModInitializer {
    
    @Override
    public void onInitializeClient() {
        // Слушатель желтых сообщений из чата
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            String text = message.getString();
            // Желтое сообщение о покупке
            if (text.contains("У вас купили") || text.contains("У Вас купили")) {
                PveBotConfig.itemBought = true;
            }
            // Желтое сообщение об успешном перевыставлении
            if (text.contains("Предметы успешно перевыставлены")) {
                PveBotConfig.itemsRelisted = true;
            }
        });

        // Бинд "C" для дампа GUI
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            ScreenKeyboardEvents.allowKeyPress(screen).register((scr, event) -> {
                // В 26.3 event.action() нет, allowKeyPress срабатывает только на нажатие
                if (event.key() == InputConstants.KEY_C) {
                    dumpSlotsToClipboard();
                    return false;
                }
                return true;
            });
        });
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
                
                // Безопасно выводим компоненты, чтобы Paper не крашил игру
                try {
                    sb.append("  Components: ").append(stack.getComponents().toString()).append("\n");
                } catch (Throwable t) {
                    sb.append("  Components: [ERROR PARSING]\n");
                }
            }
        }
        
        // Ограничиваем длину, чтобы избежать OutOfMemoryError в SDL Clipboard
        String result = sb.toString();
        if (result.length() > 50000) {
            result = result.substring(0, 50000) + "\n... [TRUNCATED DUE TO SIZE] ...";
        }
        
        mc.keyboardHandler.setClipboard(result);
        mc.player.sendSystemMessage(net.minecraft.network.chat.Component.literal("§a[DEBUG] Дамп скопирован в буфер (Слотов: " + size + ")"));
    }
}
