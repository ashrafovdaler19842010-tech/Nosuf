package com.example.client.util;

import com.example.client.config.AuraConfig;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper; // Новый пакет
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

public class ChatCommandHandler {
    
    public static void init() {
        // Регистрируем клавишу (по умолчанию R)
        AuraConfig.auraBind = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.killaura.toggle",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                "category.killaura"
        ));

        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String msg = message.trim();
            Minecraft mc = Minecraft.getInstance();

            if (msg.toLowerCase().startsWith("aura bind ")) {
                String keyName = msg.substring("aura bind ".length()).trim().toUpperCase();
                int keyCode = getKeyCode(keyName);
                
                if (keyCode != -1) {
                    AuraConfig.auraBind.setKey(InputConstants.Type.KEYSYM.getOrCreate(keyCode));
                    mc.options.save();
                    if (mc.player != null) {
                        mc.player.sendSystemMessage(Component.literal("§a[KillAura] Бинд изменён на: " + keyName));
                    }
                } else {
                    if (mc.player != null) {
                        mc.player.sendSystemMessage(Component.literal("§c[KillAura] Неизвестная клавиша!"));
                    }
                }
                return false;
            }
            
            return true;
        });
    }

    private static int getKeyCode(String key) {
        return switch (key.toUpperCase()) {
            case "X", "Ч" -> GLFW.GLFW_KEY_X;
            case "C", "С" -> GLFW.GLFW_KEY_C;
            case "V", "М" -> GLFW.GLFW_KEY_V;
            case "B", "И" -> GLFW.GLFW_KEY_B;
            case "R", "К" -> GLFW.GLFW_KEY_R;
            case "F", "А" -> GLFW.GLFW_KEY_F;
            case "G", "П" -> GLFW.GLFW_KEY_G;
            case "Z", "Я" -> GLFW.GLFW_KEY_Z;
            case "T", "Е" -> GLFW.GLFW_KEY_T;
            default -> -1;
        };
    }
}
