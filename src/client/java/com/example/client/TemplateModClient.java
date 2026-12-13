package com.example.client;

import com.example.client.pve.PveBotManager;
import com.example.client.util.ChatCommandHandler;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
// ВАЖНО: В 26.3 KeyBindingHelper переименован в KeyMappingHelper
import net.fabricmc.fabric.api.client.keybinding.v1.KeyMappingHelper; 
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public class TemplateModClient implements ClientModInitializer {
    private static KeyMapping dumpSlotsKey;

    @Override
    public void onInitializeClient() {
        ChatCommandHandler.init();

        // Создаем категорию для нашего бинда
        KeyMapping.Category CATEGORY = KeyMapping.Category.register(
                ResourceLocation.fromNamespaceAndPath("nosuf", "main")
        );

        // Регистрация бинда на клавишу C (с учетом изменений 26.3)
        dumpSlotsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.nosuf.dump_slots",          // Имя бинда
                InputConstants.Type.KEYBOARD,    // БЫЛО: KEYSYM -> СТАЛО: KEYBOARD
                InputConstants.KEY_C,            // БЫЛО: GLFW.GLFW_KEY_C -> СТАЛО: InputConstants.KEY_C
                CATEGORY                         // Категория
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) return;

            // Проверка нажатия клавиши C
            while (dumpSlotsKey.consumeClick()) {
                dumpSlotsToClipboard(client);
            }

            // Запуск логики PVE-бота каждый тик
            PveBotManager.tick();
        });
    }

    private void dumpSlotsToClipboard(Minecraft client) {
        if (client.player.containerMenu == null || client.player.containerMenu.slots.isEmpty()) {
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
                String nbt = stack.getComponents().toString(); // Здесь будет CustomModelData

                sb.append("Слот ").append(i).append(": ").append(itemId)
                  .append(" | Имя: ").append(displayName)
                  .append(" | Кол-во: ").append(count)
                  .append("\nДоп: ").append(nbt).append("\n");
            }
        }
        sb.append("--- КОНЕЦ СПИСКА ---");

        client.keyboardHandler.setClipboard(sb.toString());
        client.player.sendSystemMessage(Component.literal("§a[PVE] Информация о слотах скопирована в буфер обмена!"));
    }
}
