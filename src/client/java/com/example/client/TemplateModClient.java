package com.example.client;

import com.example.client.pve.PveBotManager;
import com.example.client.util.ChatCommandHandler;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public class TemplateModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ChatCommandHandler.init();

        // Регистрируем событие клавиатуры для каждого нового экрана
        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (screen instanceof AbstractContainerScreen) {
                // Привязываем событие allowKeyPress к текущему экрану
                ScreenKeyboardEvents.allowKeyPress(screen).register((screenInstance, key, scancode, modifiers) -> {
                    // Проверяем, что нажата именно клавиша C
                    if (key == InputConstants.KEY_C) {
                        dumpSlotsToClipboard(Minecraft.getInstance());
                        return false; // Отменяем стандартную обработку клавиши (чтобы 'c' не писалась в поиске)
                    }
                    return true; // Остальные клавиши пропускаем
                });
            }
        });

        // Запуск тика бота
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) return;
            PveBotManager.tick();
        });
    }

    private void dumpSlotsToClipboard(Minecraft client) {
        if (client.player == null || client.player.containerMenu == null || client.player.containerMenu.slots.isEmpty()) {
            client.player.sendSystemMessage(Component.literal("§cМеню не открыто!"));
            return;
        }

        StringBuilder sb = new StringBuilder("--- СОДЕРЖИМОЕ ОТКРЫТОГО МЕНЮ ---\n");
        for (int i = 0; i < client.player.containerMenu.slots.size(); i++) {
            ItemStack stack = client.player.containerMenu.slots.get(i).getItem();
            if (!stack.isEmpty()) {
                String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
                String displayName = stack.getHoverName().getString();
                int count = stack.getCount();
                // Достаем АБСОЛЮТНО ВСЕ компоненты (включая CustomModelData, Lore, NBT)
                String components = stack.getComponents().toString(); 

                sb.append("Слот ").append(i).append(":\n")
                  .append("  ID: ").append(itemId).append("\n")
                  .append("  Имя: ").append(displayName).append("\n")
                  .append("  Кол-во: ").append(count).append("\n")
                  .append("  Данные: ").append(components).append("\n\n");
            }
        }
        sb.append("--- КОНЕЦ СПИСКА ---");

        client.keyboardHandler.setClipboard(sb.toString());
        client.player.sendSystemMessage(Component.literal("§a[PVE] Полные данные о слотах скопированы в буфер!"));
    }
}
