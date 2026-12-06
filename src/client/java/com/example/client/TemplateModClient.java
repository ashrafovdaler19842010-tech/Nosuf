package com.example.client;

import com.example.client.modules.ClickSimulator;
import com.example.client.modules.ConditionChecker;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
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

    // В 26.3 категория — зарегистрированный объект KeyMapping.Category, а не строка.
    private static final KeyMapping.Category NOSUF_CATEGORY = KeyMapping.Category.register(
        Identifier.fromNamespaceAndPath("nosuf", "main")
    );

    public static KeyMapping TRIGGER_BOT_KEY;
    private static boolean wasMiddleDown = false;

    @Override
    public void onInitializeClient() {
        // Загружаем сохранения при старте игры
        ConfigManager.load();

        String[] nosufSounds = {"gui_soft_click", "gui_pop", "gui_bubble", "gui_switch", "gui_glass"};
        for (String s : nosufSounds) {
            Identifier id = Identifier.fromNamespaceAndPath("nosuf", s);
            Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
        }

        // Передаём объект NOSUF_CATEGORY вместо строки.
        TRIGGER_BOT_KEY = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.nosuf.triggerbot",
            InputConstants.Type.KEYBOARD, // KEYSYM переименован в KEYBOARD
            InputConstants.UNKNOWN.getValue(),
            NOSUF_CATEGORY
        ));

        HudRenderer.register();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;

            // ✅ ИСПРАВЛЕНО: используем while вместо if.
            // Это гарантирует, что ни одно нажатие не будет пропущено.
            while (TRIGGER_BOT_KEY.consumeClick()) {
                // Переключаем состояние в ConditionChecker
                ConditionChecker.enabled = !ConditionChecker.enabled;
                for (ClickGuiScreen.VisualModule mod : ClickGuiScreen.MODULES) {
                    if (mod.name.equals("TriggerBot")) {
                        mod.enabled = ConditionChecker.enabled;
                    }
                }
            }

            // === ЛОГИКА ТРИГГЕР-БОТА ===
            // Если все условия совпали, имитируем нажатие ЛКМ
            if (ConditionChecker.isReadyToAttack()) {
                ClickSimulator.simulateLeftClick();
            }

            // Если открыт GUI, не обрабатываем клики мыши по миру
            if (client.gui.screen() != null) return;

            // ✅ В 26.3 isKeyDown принимает только int (без Window).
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
                return false; // Отменяем отправку сообщения в чат (никто не узнает)
            }
            return true;
        });
    }
}
