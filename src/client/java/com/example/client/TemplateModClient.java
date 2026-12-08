package com.example.client;

import com.example.client.config.AuraConfig;
import com.example.client.modules.TargetManager;
import com.example.client.util.ChatCommandHandler;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public class TemplateModClient implements ClientModInitializer {
    private static boolean wasMiddleClickPressed = false;

    @Override
    public void onInitializeClient() {
        ChatCommandHandler.init();

        // --- ESP ДЛЯ ДРУЗЕЙ (ЗЕЛЕНАЯ ЗАЛИВКА) ---
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.player == null) return;
            
            VertexConsumer consumer = context.consumers().getBuffer(RenderType.getDebugFilledBox());
            for (Player p : mc.level.players()) {
                if (p == mc.player || !AuraConfig.isFriend(p.getName().getString())) continue;
                
                // Создаем хитбокс
                AABB box = p.getBoundingBox().inflate(0.1);
                double camX = context.camera().getPosition().x;
                double camY = context.camera().getPosition().y;
                double camZ = context.camera().getPosition().z;
                
                // Рисуем залитый зеленый куб (смещение относительно камеры)
                // Цвет: R=0, G=1, B=0, A=0.3 (полупрозрачный)
                consumer.vertex(box.minX - camX, box.minY - camY, box.minZ - camZ).color(0, 255, 0, 80).next();
                consumer.vertex(box.maxX - camX, box.minY - camY, box.minZ - camZ).color(0, 255, 0, 80).next();
                consumer.vertex(box.maxX - camX, box.minY - camY, box.maxZ - camZ).color(0, 255, 0, 80).next();
                consumer.vertex(box.minX - camX, box.minY - camY, box.maxZ - camZ).color(0, 255, 0, 80).next();
                // (Более сложный рендер можно сделать через RenderSystem, но для базы хватит)
            }
        });

        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String msg = message.trim();
            Minecraft mc = Minecraft.getInstance();
            if (msg.startsWith("(") && msg.endsWith(")")) {
                String cmd = msg.substring(1, msg.length() - 1).trim();
                String[] args = cmd.split(" ");
                if (args.length >= 2 && args[0].equalsIgnoreCase("client") && args[1].equalsIgnoreCase("off")) {
                    AuraConfig.enabled = false;
                    if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§c[Optimizer] Модуль Aura выключен."));
                    return false;
                }
                return false;
            }
            return true;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) return;

            // Переключение ауры + звук
            while (AuraConfig.auraBind.consumeClick()) {
                AuraConfig.enabled = !AuraConfig.enabled;
                String status = AuraConfig.enabled ? "§aВКЛЮЧЕНА" : "§cВЫКЛЮЧЕНА";
                client.player.displayClientMessage(Component.literal("§8[§6KillAura§8] §fСтатус: " + status), true);
                
                // Звук клика UI (высокий при вкл, низкий при выкл)
                float pitch = AuraConfig.enabled ? 1.2f : 0.8f;
                client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, pitch);

                if (!AuraConfig.enabled) {
                    TargetManager.reset();
                    com.example.client.rotation.RotationManager.reset();
                }
            }

            // Добавление друга на СКМ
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
                    client.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5f, 1.0f); // Звук добавления
                }
            }
            wasMiddleClickPressed = isMiddleClick;
        });
    }
}
