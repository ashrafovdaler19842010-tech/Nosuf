package com.example.client;

import com.example.client.modules.AimBot;
import com.example.client.modules.ClickSimulator;
import com.example.client.modules.ConditionChecker;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.KeyMapping;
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

    private static final KeyMapping.Category NOSUF_CATEGORY = KeyMapping.Category.register(
        Identifier.fromNamespaceAndPath("nosuf", "main")
    );

    public static KeyMapping TRIGGER_BOT_KEY;
    public static KeyMapping AIM_BOT_KEY;
    private static boolean wasMiddleDown = false;

    @Override
    public void onInitializeClient() {
        ConfigManager.load();

        String[] nosufSounds = {"gui_soft_click", "gui_pop", "gui_bubble", "gui_switch", "gui_glass"};
        for (String s : nosufSounds) {
            Identifier id = Identifier.fromNamespaceAndPath("nosuf", s);
            Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
        }

        // --- РЕГИСТРАЦИЯ БИНДОВ ---
        TRIGGER_BOT_KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.nosuf.triggerbot", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), NOSUF_CATEGORY
        ));
        AIM_BOT_KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.nosuf.aimbot", InputConstants.Type.KEYBOARD, InputConstants.UNKNOWN.getValue(), NOSUF_CATEGORY
        ));

        HudRenderer.register();
        
        // Рендер HP над головой
        WorldRenderEvents.AFTER_ENTITIES.register(HealthRenderer::render);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;

            // Обновляем анимацию HUD Аимбота каждый тик
            HudRenderer.tickAnimations();

            AimBot.onTick();

            // Вкл/выкл Триггербота
            while (TRIGGER_BOT_KEY.consumeClick()) {
                ConditionChecker.enabled = !ConditionChecker.enabled;
                for (ClickGuiScreen.VisualModule mod : ClickGuiScreen.MODULES) {
                    if (mod.name.equals("TriggerBot")) mod.enabled = ConditionChecker.enabled;
                }
                ConfigManager.save();
            }

            // Вкл/выкл Аимбота
            while (AIM_BOT_KEY.consumeClick()) {
                AimBot.enabled = !AimBot.enabled;
                for (ClickGuiScreen.VisualModule mod : ClickGuiScreen.MODULES) {
                    if (mod.name.equals("AimBot")) mod.enabled = AimBot.enabled;
                }
                ConfigManager.save();
            }

            if (ConditionChecker.isReadyToAttack()) {
                ClickSimulator.simulateLeftClick();
            }

            if (client.gui.screen() != null) return;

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
                client.execute(() -> client.gui.setScreen(new ClickGuiScreen()));
                return false;
            }
            return true;
        });
    }
}
