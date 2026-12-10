package com.example.client;

import com.example.client.pve.PveBotManager;
import com.example.client.util.ChatCommandHandler;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;

public class TemplateModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ChatCommandHandler.init();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) return;

            // Запуск логики PVE-бота каждый тик
            PveBotManager.tick();
        });
    }
}
