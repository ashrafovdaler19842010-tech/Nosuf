package com.example.client.util;

import com.example.client.config.AuraConfig;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import java.io.RandomAccessFile;

public class ChatCommandHandler {

    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath("nosuf", "killaura")
    );

    public static void init() {
        AuraConfig.auraBind = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.killaura.toggle",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_R,
                CATEGORY
        ));

        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String msg = message.trim();
            Minecraft mc = Minecraft.getInstance();

            if (msg.toLowerCase().startsWith("aura bind ")) {
                String keyName = msg.substring("aura bind ".length()).trim().toUpperCase();
                int keyCode = getKeyCode(keyName);
                if (keyCode != -1) {
                    AuraConfig.auraBind.setKey(InputConstants.Type.KEYBOARD.getOrCreate(keyCode));
                    KeyMapping.resetMapping();
                    mc.options.save();
                    if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§a[KillAura] Бинд: " + keyName));
                }
                return false;
            }

            // Команда настройки индикатора (aura attack 79-95)
            if (msg.toLowerCase().startsWith("aura attack ")) {
                try {
                    String[] parts = msg.substring("aura attack ".length()).trim().split("-");
                    if (parts.length == 2) {
                        float min = Float.parseFloat(parts[0]) / 100f;
                        float max = Float.parseFloat(parts[1]) / 100f;
                        AuraConfig.attackMinIndicator = Math.max(0, min);
                        AuraConfig.attackMaxIndicator = Math.min(1, max);
                        if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§a[KillAura] Индикатор: " + parts[0] + "%-" + parts[1] + "%"));
                    }
                } catch (Exception ignored) {}
                return false;
            }

            if (msg.equalsIgnoreCase("clear log")) {
                if (mc.gui != null && mc.gui.hud != null) {
                    mc.gui.hud.getChat().clearMessages(true);
                }
                try {
                    java.io.File logFile = new java.io.File(mc.gameDirectory, "logs/latest.log");
                    if (logFile.exists()) {
                        try (RandomAccessFile raf = new RandomAccessFile(logFile, "rw")) {
                            raf.setLength(0);
                        }
                    }
                } catch (Exception ignored) {}
                if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§a[KillAura] Чат и логи очищены."));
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
