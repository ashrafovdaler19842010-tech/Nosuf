package com.example.client;

import com.example.client.config.AuraConfig;
import com.example.client.rotation.HumanRecorder;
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
        HumanRecorder.init();
        ChatCommandHandler.init();

        // END_CLIENT_TICK выполняется после того, как все моды (включая Думика) обновили свои углы
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) return;

            // Тик записи
            HumanRecorder.tick();
            
            // Накладываем наши движения поверх Думика
            HumanRecorder.updateRotation();

            // Вкл/выкл ауры
            while (AuraConfig.auraBind.consumeClick()) {
                AuraConfig.enabled = !AuraConfig.enabled;
                String status = AuraConfig.enabled ? "§aВКЛ" : "§cВЫКЛ";
                client.gui.hud.setOverlayMessage(Component.literal("§8[§6Humanize§8] §f" + status), false);
                float pitch = AuraConfig.enabled ? 1.2f : 0.8f;
                client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, pitch);
            }

            // Друзья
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
