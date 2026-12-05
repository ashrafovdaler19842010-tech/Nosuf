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

public class TemplateModClient implements ClientModInitializer {
    
    private static boolean wasMiddleDown = false;

    @Override
    public void onInitializeClient() {
        String[] nosufSounds = {"gui_soft_click", "gui_pop", "gui_bubble", "gui_switch", "gui_glass"};
        for (String s : nosufSounds) {
            Identifier id = Identifier.fromNamespaceAndPath("nosuf", s);
            Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
        }

        HudRenderer.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.screen != null) return;

            // --- ЛОГИКА KILLAURA ---
            KillAuraModule.tick();

            // --- ЛОГИКА БИНДОВ ---
            for (ClickGuiScreen.VisualModule mod : ClickGuiScreen.MODULES) {
                if (mod.boundKey != -1) {
                    // Если кнопка зажата (проверяем через InputConstants)
                    if (InputConstants.isKeyDown(mod.boundKey)) {
                        if (mod.name.equals("KillAura")) {
                            KillAuraModule.enabled = !KillAuraModule.enabled;
                            mod.enabled = KillAuraModule.enabled;
                        } else {
                            mod.enabled = !mod.enabled;
                        }
                    }
                }
            }

            // --- ЛОГИКА ДРУЗЕЙ (СРЕДНЯЯ КНОПКА) ---
            boolean isMiddleDown = InputConstants.isKeyDown(InputConstants.MOUSE_BUTTON_MIDDLE);
            if (isMiddleDown && !wasMiddleDown) {
                // Используем hitResult для точного определения сущности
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
                client.execute(() -> client.gui.setScreen(new ClickGuiScreen()));
                return false;
            }
            if (message.trim().equalsIgnoreCase("(aura)")) {
                KillAuraModule.toggle();
                return false;
            }
            return true;
        });
    }
}
