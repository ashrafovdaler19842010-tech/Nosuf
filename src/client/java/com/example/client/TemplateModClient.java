package com.example.client;

import com.example.client.pve.PveBotManager;
import com.example.client.util.ChatCommandHandler;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
// В 26.3 используется пакет keymapping (а не keybinding)
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
// ResourceLocation переименован в Identifier
import net.minecraft.util.Identifier;
import net.minecraft.world.item.ItemStack;

public class TemplateModClient implements ClientModInitializer {
    private static KeyMapping dumpSlotsKey;

    @Override
    public void onInitializeClient() {
        ChatCommandHandler.init();

        // Создаем категорию для бинда. Используем Identifier вместо ResourceLocation.
        KeyMapping.Category CATEGORY = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("nosuf", "main")
        );

        // Регистрация бинда на клавишу C (актуальные классы для 26.3)
        dumpSlotsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.nosuf.dump_slots",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_C,
                CATEGORY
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
