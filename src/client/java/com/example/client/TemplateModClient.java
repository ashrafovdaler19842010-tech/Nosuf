package com.example.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public class TemplateModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
                String[] nosufSounds = {"gui_soft_click", "gui_pop", "gui_bubble", "gui_switch", "gui_glass"};
        for (String s : nosufSounds) {
            Identifier id = Identifier.fromNamespaceAndPath("nosuf", s);
            Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
        }

        // Перехватываем отправку сообщений до отправки на сервер
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            if (message.trim().equalsIgnoreCase("(nosuf)")) {
                Minecraft client = Minecraft.getInstance();
                client.execute(() -> client.gui.setScreen(new ClickGuiScreen()));
                // Блокируем отправку на сервер — в чат ничего не попадёт
                return false;
            }
            return true;
        });
    }
}
