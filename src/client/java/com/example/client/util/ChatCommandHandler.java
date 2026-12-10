package com.example.client.util;

import com.example.client.config.AuraConfig;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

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
            if (mc.player == null) return true;

            // aura bind R
            if (msg.toLowerCase().startsWith("aura bind ")) {
                String keyName = msg.substring("aura bind ".length()).trim().toUpperCase();
                int keyCode = getKeyCode(keyName);
                if (keyCode != -1) {
                    AuraConfig.auraBind.setKey(InputConstants.Type.KEYBOARD.getOrCreate(keyCode));
                    KeyMapping.resetMapping();
                    mc.options.save();
                    mc.player.sendSystemMessage(Component.literal("§a[Aura] Бинд: " + keyName));
                }
                return false;
            }

            // aim range 3.765
            if (msg.toLowerCase().startsWith("aim range ")) {
                try {
                    double val = Double.parseDouble(msg.substring("aim range ".length()).trim());
                    AuraConfig.aimRange = val;
                    mc.player.sendSystemMessage(Component.literal("§a[Aura] Радиус: " + val));
                } catch (Exception ignored) {}
                return false;
            }

            // aim speed1 20.43
            if (msg.toLowerCase().startsWith("aim speed1 ")) {
                try {
                    float val = Float.parseFloat(msg.substring("aim speed1 ".length()).trim());
                    AuraConfig.aimSpeed1 = val;
                    mc.player.sendSystemMessage(Component.literal("§a[Aura] Speed1: " + val));
                } catch (Exception ignored) {}
                return false;
            }

            // aim speed2 40.31
            if (msg.toLowerCase().startsWith("aim speed2 ")) {
                try {
                    float val = Float.parseFloat(msg.substring("aim speed2 ".length()).trim());
                    AuraConfig.aimSpeed2 = val;
                    mc.player.sendSystemMessage(Component.literal("§a[Aura] Speed2: " + val));
                } catch (Exception ignored) {}
                return false;
            }

            // aura aim only Y / X / XY
            if (msg.equalsIgnoreCase("aura aim only Y")) {
                AuraConfig.aimMode = AuraConfig.AimMode.Y_ONLY;
                mc.player.sendSystemMessage(Component.literal("§a[Aura] Режим: Только по Y"));
                return false;
            }
            if (msg.equalsIgnoreCase("aura aim only X")) {
                AuraConfig.aimMode = AuraConfig.AimMode.X_ONLY;
                mc.player.sendSystemMessage(Component.literal("§a[Aura] Режим: Только по X"));
                return false;
            }
            if (msg.equalsIgnoreCase("aura aim XY")) {
                AuraConfig.aimMode = AuraConfig.AimMode.XY;
                mc.player.sendSystemMessage(Component.literal("§a[Aura] Режим: X и Y"));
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
            default -> -1;
        };
    }
}
