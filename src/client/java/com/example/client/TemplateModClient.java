package com.example.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;

import java.util.HashSet;
import java.util.Set;

public class TemplateModClient implements ClientModInitializer {
    
    private static boolean wasMiddleDown = false;
    private static boolean wasFreeLookKeyDown = false;
    private static final Set<Integer> pressedKeys = new HashSet<>();

    @Override
    public void onInitializeClient() {
        String[] nosufSounds = {"gui_soft_click", "gui_pop", "gui_bubble", "gui_switch", "gui_glass"};
        for (String s : nosufSounds) {
            Identifier id = Identifier.fromNamespaceAndPath("nosuf", s);
            Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
        }

        HudRenderer.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;

            // 1. Принудительно выключаем Free Look, если KillAura выключена
            if (!KillAuraModule.enabled) {
                KillAuraModule.freeLookEnabled = false;
            }

            // 2. Логика Free Look (только если открыт мир и включена аура)
            if (client.gui.screen() == null && KillAuraModule.enabled) {
                boolean isFreeLookKeyDown = InputConstants.isKeyDown(InputConstants.KEY_LALT);
                if (isFreeLookKeyDown && !wasFreeLookKeyDown) {
                    KillAuraModule.toggleFreeLook();
                }
                wasFreeLookKeyDown = isFreeLookKeyDown;
            } else {
                // Если открыли меню (или аура выключена), принудительно выключаем Free Look
                if (KillAuraModule.freeLookEnabled) {
                    KillAuraModule.freeLookEnabled = false;
                }
                wasFreeLookKeyDown = false;
            }

            // 3. Тик самой KillAura (работает даже в меню)
            KillAuraModule.tick();

            // 4. Бинды и друзья (только когда GUI закрыт)
            if (client.gui.screen() != null) return;

            for (ClickGuiScreen.VisualModule mod : ClickGuiScreen.MODULES) {
                if (mod.boundKey != -1) {
                    boolean isDown = InputConstants.isKeyDown(mod.boundKey);
                    if (isDown && !pressedKeys.contains(mod.boundKey)) {
                        pressedKeys.add(mod.boundKey);
                        mod.enabled = !mod.enabled;
                        if (mod.name.equals("KillAura")) KillAuraModule.enabled = mod.enabled;
                    } else if (!isDown) {
                        pressedKeys.remove(mod.boundKey);
                    }
                }
            }

            boolean isMiddleDown = InputConstants.isKeyDown(InputConstants.MOUSE_BUTTON_MIDDLE);
            if (isMiddleDown && !wasMiddleDown) {
                if (client.hitResult instanceof EntityHitResult entityHit) {
                    Entity target = entityHit.getEntity();
                    if (target instanceof LivingEntity && target != client.player) {
                        String name = target.getName().getString();
                        if (FriendSyncManager.isFriend(name)) {
                            FriendSyncManager.removeFriend(name);
                            client.player.sendSystemMessage(Component.literal("§cУдален из друзей: " + name));
                        } else {
                            FriendSyncManager.addFriend(name);
                            client.player.sendSystemMessage(Component.literal("§aДобавлен в друзья: " + name));
                        }
                    }
                }
            }
            wasMiddleDown = isMiddleDown;
        });

        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            if (message.trim().equalsIgnoreCase("(nosuf)")) {
                Minecraft client = Minecraft.getInstance();
                client.execute(() -> {
                    KillAuraModule.freeLookEnabled = false; // Выключаем перед открытием
                    client.gui.setScreen(new ClickGuiScreen());
                });
                return false;
            }
            return true;
        });
    }
}
