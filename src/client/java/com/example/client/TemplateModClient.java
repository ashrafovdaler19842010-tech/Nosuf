package com.example.client;

import com.example.client.pvp.*;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

public class TemplateModClient implements ClientModInitializer {

    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath("nosuf", "main"));

    private static KeyMapping aimKey;
    private static KeyMapping triggerKey;

    @Override
    public void onInitializeClient() {
        aimKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.nosuf.aim", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), CATEGORY));
        triggerKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.nosuf.trigger", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), CATEGORY));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (PveBotManager.isRunning) PveBotManager.tick();
            TriggerBot.tick();
            AimAssist.tick();

            while (aimKey.consumeClick()) {
                AimAssist.enabled = !AimAssist.enabled;
                chat(client, "§a[AIM] " + (AimAssist.enabled ? "ON" : "OFF"));
            }
            while (triggerKey.consumeClick()) {
                TriggerBot.enabled = !TriggerBot.enabled;
                chat(client, "§a[TRIGGER] " + (TriggerBot.enabled ? "ON" : "OFF"));
            }
        });

        EspRenderer.register();
        HudRenderer.register();
        // 其余命令/消息监听保持不变
    }
}
