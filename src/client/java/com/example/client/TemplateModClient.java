package com.example.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.LivingEntity;
import org.lwjgl.glfw.GLFW;

public class TemplateModClient implements ClientModInitializer {
    
    private static boolean wasMiddleDown = false;

    @Override
    public void onInitializeClient() {
        String[] nosufSounds = {"gui_soft_click", "gui_pop", "gui_bubble", "gui_switch", "gui_glass"};
        for (String s : nosufSounds) {
            Identifier id = Identifier.fromNamespaceAndPath("nosuf", s);
            Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
        }

        // Твой HUD
        HudRenderer.register();

        // ЛОВИМ СРЕДНЮЮ КНОПКУ МЫШИ (Добавление в друзья)
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.screen != null) return;

            long window = client.getWindow().getWindow();
            boolean isMiddleDown = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_MIDDLE) == GLFW.GLFW_PRESS;

            if (isMiddleDown && !wasMiddleDown) {
                // Если смотрим на игрока/моба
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

        // Твоя команда (nosuf)
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            if (message.trim().equalsIgnoreCase("(nosuf)")) {
                Minecraft client = Minecraft.getInstance();
                client.execute(() -> client.gui.setScreen(new ClickGuiScreen()));
                return false;
            }
            return true;
        });
    }
}
