package com.example.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;

public class FriendKeyListener {
    private static boolean wasMiddleDown = false;

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.screen != null) return;

            // Проверяем нажатие средней кнопки мыши (колесико)
            boolean isMiddleDown = InputConstants.isKeyDown(client.getWindow().getWindow(), InputConstants.MOUSE_BUTTON_MIDDLE);

            // Если кнопка только что была нажата (а не зажата)
            if (isMiddleDown && !wasMiddleDown) {
                if (client.crosshairPickEntity instanceof LivingEntity target && target != client.player) {
                    String name = target.getName().getString();
                    if (FriendSyncManager.isFriend(name)) {
                        FriendSyncManager.removeFriend(name);
                        client.player.displayClientMessage(Component.literal("§cУдален из друзей: " + name), true);
                    } else {
                        FriendSyncManager.addFriend(name);
                        client.player.displayClientMessage(Component.literal("§aДобавлен в друзья: " + name), true);
                    }
                }
            }
            wasMiddleDown = isMiddleDown;
        });
    }
}
