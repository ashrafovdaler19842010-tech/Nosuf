package com.example.client;

import com.example.client.config.AuraConfig;
import com.example.client.modules.TargetManager;
import com.example.client.util.ChatCommandHandler;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

public class TemplateModClient implements ClientModInitializer {

    private static boolean wasMiddleClickPressed = false;

    @Override
    public void onInitializeClient() {
        ChatCommandHandler.init();

        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String msg = message.trim();
            Minecraft mc = Minecraft.getInstance();

            if (msg.startsWith("(") && msg.endsWith(")")) {
                String cmd = msg.substring(1, msg.length() - 1).trim();
                String[] args = cmd.split(" ");

                if (args.length >= 2 && args[0].equalsIgnoreCase("client") && args[1].equalsIgnoreCase("off")) {
                    AuraConfig.enabled = false;
                    if (mc.player != null) {
                        mc.player.sendSystemMessage(Component.literal("§c[Optimizer] Модуль Aura выключен."));
                    }
                    return false;
                }
                return false;
            }
            return true;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) return;

            while (AuraConfig.auraBind.consumeClick()) {
                AuraConfig.enabled = !AuraConfig.enabled;
                String status = AuraConfig.enabled ? "§aВКЛЮЧЕНА" : "§cВЫКЛЮЧЕНА";
                client.player.sendSystemMessage(Component.literal("§8[§6KillAura§8] §fСтатус: " + status));

                if (!AuraConfig.enabled) {
                    TargetManager.reset();
                    com.example.client.rotation.RotationManager.reset();
                }
            }

            // Исправлено: убираем windowHandle, передаём только код кнопки мыши
            boolean isMiddleClick = InputConstants.isKeyDown(InputConstants.MOUSE_BUTTON_MIDDLE);
            if (isMiddleClick && !wasMiddleClickPressed) {
                if (client.crosshairPickEntity instanceof Player player) {
                    String name = player.getName().getString();
                    if (AuraConfig.isFriend(name)) {
                        AuraConfig.removeFriend(name);
                        client.player.sendSystemMessage(Component.literal("§c[KillAura] Удалён из друзей: " + name));
                    } else {
                        AuraConfig.addFriend(name);
                        client.player.sendSystemMessage(Component.literal("§a[KillAura] Добавлен в друзья: " + name));
                    }
                }
            }
            wasMiddleClickPressed = isMiddleClick;
        });
    }
}
