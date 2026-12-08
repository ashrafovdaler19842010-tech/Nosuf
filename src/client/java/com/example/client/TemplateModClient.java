package com.example.client;

import com.example.client.config.AuraConfig;
import com.example.client.modules.TargetManager;
import com.example.client.util.ChatCommandHandler;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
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

            // 1. Подсветка друзей (ESP через свечение)
            for (Player p : client.level.players()) {
                if (p == client.player) continue;
                if (AuraConfig.isFriend(p.getName().getString())) {
                    p.setGlowingTag(true);
                } else {
                    p.setGlowingTag(false);
                }
            }

            // 2. Переключение ауры + звук и сообщение над хотбаром
            while (AuraConfig.auraBind.consumeClick()) {
                AuraConfig.enabled = !AuraConfig.enabled;
                String status = AuraConfig.enabled ? "§aВКЛЮЧЕНА" : "§cВЫКЛЮЧЕНА";
                
                // ИСПРАВЛЕНО: используем client.gui.hud для вывода над хотбаром
                client.gui.hud.setOverlayMessage(Component.literal("§8[§6KillAura§8] §fСтатус: " + status), false);
                
                float pitch = AuraConfig.enabled ? 1.2f : 0.8f;
                client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, pitch);

                if (!AuraConfig.enabled) {
                    TargetManager.reset();
                    com.example.client.rotation.RotationManager.reset();
                }
            }

            // 3. Добавление друга на СКМ + звук
            boolean isMiddleClick = client.mouseHandler.isMiddlePressed();
            if (isMiddleClick && !wasMiddleClickPressed) {
                if (client.crosshairPickEntity instanceof Player player) {
                    String name = player.getName().getString();
                    if (AuraConfig.isFriend(name)) {
                        AuraConfig.removeFriend(name);
                        client.player.sendSystemMessage(Component.literal("§c[KillAura] Удалён из друзей: §f" + name));
                    } else {
                        AuraConfig.addFriend(name);
                        client.player.sendSystemMessage(Component.literal("§a[KillAura] Добавлен новый друг: §e" + name));
                    }
                    client.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5f, 1.0f);
                }
            }
            wasMiddleClickPressed = isMiddleClick;
        });
    }
}
