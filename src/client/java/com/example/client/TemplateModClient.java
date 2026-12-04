package com.example.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.Minecraft;

public class TemplateModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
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
