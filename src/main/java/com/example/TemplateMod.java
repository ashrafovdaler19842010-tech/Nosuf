package com.example.client;

import net.fabricmc.api.ClientModInitializer;
// В 26.3 используется ClientCommands, а не ClientCommandManager
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.ClientCommands;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class TemplateModClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        // 1. Регистрируем HUD
        HudRenderer.register();

        // 2. Регистрируем команду /nosuf
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            dispatcher.register(ClientCommands.literal("nosuf").executes(context -> {
                Minecraft client = Minecraft.getInstance();
                if (client.player != null) {
                    client.player.displayClientMessage(
                        Component.literal("§aOptiCore: HUD активирован!"), false
                    );
                }
                return 1;
            }));
        });
    }
}
