package com.example.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.Minecraft;

public class TemplateModClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        // 1. Регистрируем наш HUD
        HudRenderer.register();

        // 2. Регистрируем команду /nosuf
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommandManager.literal("nosuf").executes(context -> {
                // Пока что команда просто выводит сообщение в чат.
                // Сюда мы позже повесим открытие CheatScreen.
                Minecraft client = Minecraft.getInstance();
                if (client.player != null) {
                    client.player.displayClientMessage(
                        net.minecraft.network.chat.Component.literal("§aOptiCore: HUD активирован!"), false
                    );
                }
                return 1;
            }));
        });
    }
}
