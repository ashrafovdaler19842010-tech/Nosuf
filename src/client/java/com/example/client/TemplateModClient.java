package com.example.client;

import com.example.client.config.AuraConfig;
import com.example.client.modules.TargetManager;
import com.example.client.util.ChatCommandHandler;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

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
                    if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§c[Optimizer] Модуль Aura выключен."));
                    return false;
                }
                return false;
            }
            return true;
        });

        // --- NAMETAGS ЧЕРЕЗ СТЕНЫ ---
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.player == null || context.camera() == null) return;

            for (Player p : mc.level.players()) {
                if (p == mc.player || p.isInvisible()) continue;
                if (mc.player.distanceToSqr(p) > 4096) continue; // 64 блока

                String name = p.getName().getString();
                boolean isFriend = AuraConfig.isFriend(name);
                int color = isFriend ? 0xFF00FF00 : 0xFFFFFFFF; // Зеленый друг, белый враг

                Vec3 pos = p.getPosition(1.0f);
                PoseStack matrices = context.matrixStack();
                
                matrices.pushPose();
                matrices.translate(pos.x - context.camera().getPosition().x, pos.y + p.getBbHeight() + 0.5 - context.camera().getPosition().y, pos.z - context.camera().getPosition().z);
                matrices.mulPose(context.camera().rotation());
                matrices.scale(-0.025f, -0.025f, 0.025f);

                RenderSystem.disableDepthTest();
                RenderSystem.enableBlend();
                
                try {
                    mc.font.drawInBatch(name, -mc.font.width(name) / 2f, 0, color, false, matrices.last().pose(), context.consumers(), net.minecraft.client.gui.Font.DisplayMode.SEE_THROUGH, 0, 0xF000F0);
                } catch (Exception ignored) {}

                RenderSystem.disableBlend();
                RenderSystem.enableDepthTest();
                matrices.popPose();
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) return;

            while (AuraConfig.auraBind.consumeClick()) {
                AuraConfig.enabled = !AuraConfig.enabled;
                String status = AuraConfig.enabled ? "§aВКЛЮЧЕНА" : "§cВЫКЛЮЧЕНА";
                client.gui.hud.setOverlayMessage(Component.literal("§8[§6Optimizer§8] §fСтатус: " + status), false);
                
                float pitch = AuraConfig.enabled ? 1.2f : 0.8f;
                client.player.playSound(SoundEvents.UI_BUTTON_CLICK.value(), 0.5f, pitch);

                if (!AuraConfig.enabled) {
                    TargetManager.reset();
                    com.example.client.rotation.RotationManager.reset();
                }
            }

            boolean isMiddleClick = client.mouseHandler.isMiddlePressed();
            if (isMiddleClick && !wasMiddleClickPressed) {
                if (client.crosshairPickEntity instanceof Player player) {
                    String name = player.getName().getString();
                    if (AuraConfig.isFriend(name)) {
                        AuraConfig.removeFriend(name);
                        client.player.sendSystemMessage(Component.literal("§c[Optimizer] Удалён из друзей: §f" + name));
                    } else {
                        AuraConfig.addFriend(name);
                        client.player.sendSystemMessage(Component.literal("§a[Optimizer] Добавлен друг: §e" + name));
                    }
                    client.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5f, 1.0f);
                }
            }
            wasMiddleClickPressed = isMiddleClick;
        });
    }
}
