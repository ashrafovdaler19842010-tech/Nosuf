package com.example.client.util;

import com.example.client.config.AuraConfig;
import com.example.client.rotation.AimRecorder;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;

public class ChatCommandHandler {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath("nosuf", "optimizator")
    );

    public static void init() {
        AuraConfig.auraBind = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.optimizator.toggle", InputConstants.Type.KEYBOARD, InputConstants.KEY_R, CATEGORY
        ));

        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String msg = message.trim();
            Minecraft mc = Minecraft.getInstance();

            if (msg.equalsIgnoreCase("aura record start")) {
                AimRecorder.startRecording();
                if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§a[Neuro] Запись начата. Идите в PvP."));
                return false;
            }

            if (msg.equalsIgnoreCase("aura record stop")) {
                AimRecorder.stopRecording();
                if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§c[Neuro] Запись остановлена."));
                return false;
            }

            if (msg.toLowerCase().startsWith("aura bind ")) {
                String keyName = msg.substring("aura bind ".length()).trim().toUpperCase();
                int keyCode = getKeyCode(keyName);
                if (keyCode != -1) {
                    AuraConfig.auraBind.setKey(InputConstants.Type.KEYBOARD.getOrCreate(keyCode));
                    KeyMapping.resetMapping();
                    mc.options.save();
                    if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§a[Optimizator] Бинд: " + keyName));
                }
                return false;
            }

            if (msg.equalsIgnoreCase("clear log")) {
                if (mc.gui != null && mc.gui.hud != null) mc.gui.hud.getChat().clearMessages(true);
                if (mc.player != null) mc.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5f, 0.5f);
                return false;
            }

            return true;
        });
    }

    private static int getKeyCode(String key) {
        return switch (key.toUpperCase()) {
            case "X", "Ч" -> InputConstants.KEY_X;
            case "C", "С" -> InputConstants.KEY_C;
            case "V", "М" -> InputConstants.KEY_V;
            case "B", "И" -> InputConstants.KEY_B;
            case "R", "К" -> InputConstants.KEY_R;
            case "F", "А" -> InputConstants.KEY_F;
            case "G", "П" -> InputConstants.KEY_G;
            case "Z", "Я" -> InputConstants.KEY_Z;
            case "T", "Е" -> InputConstants.KEY_T;
            default -> -1;
        };
    }
}
