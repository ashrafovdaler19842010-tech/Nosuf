package com.example.client;

import com.example.client.config.AuraConfig;
import com.example.client.modules.TargetManager;
import com.example.client.rotation.AimRotation;
import com.example.client.util.ChatCommandHandler;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;

public class TemplateModClient implements ClientModInitializer {
    private static boolean wasMiddleClickPressed = false;

    @Override
    public void onInitializeClient() {
        ChatCommandHandler.init();

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) return;

            // Вызов нашей ротации
            AimRotation.updateRotation();

            // Включение/выключение ауры
            while (AuraConfig.auraBind.consumeClick()) {
                AuraConfig.enabled = !AuraConfig.enabled;
                String status = AuraConfig.enabled ? "§aВКЛ" : "§cВЫКЛ";
                client.gui.hud.setOverlayMessage(Component.literal("§8[§6Aura§8] §f" + status), false);
                float pitch = AuraConfig.enabled ? 1.2f : 0.8f;
                client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, pitch);

                if (!AuraConfig.enabled) {
                    TargetManager.reset();
                }
            }

            // Добавление друзей
            boolean isMiddleClick = client.mouseHandler.isMiddlePressed();
            if (isMiddleClick && !wasMiddleClickPressed) {
                if (client.crosshairPickEntity instanceof Player player) {
                    String name = player.getName().getString();
                    if (AuraConfig.isFriend(name)) {
                        AuraConfig.removeFriend(name);
                        client.player.sendSystemMessage(Component.literal("§c[Aura] Удалён: §f" + name));
                    } else {
                        AuraConfig.addFriend(name);
                        client.player.sendSystemMessage(Component.literal("§a[Aura] Добавлен: §e" + name));
                    }
                    client.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5f, 1.0f);
                }
            }
            wasMiddleClickPressed = isMiddleClick;
        });
    }
}
