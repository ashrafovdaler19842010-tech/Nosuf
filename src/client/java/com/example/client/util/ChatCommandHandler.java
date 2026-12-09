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

    // Категория для настроек управления (маскировка под оптимизатор)
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath("nosuf", "optimizator")
    );

    public static void init() {
        // Регистрация клавиши (по умолчанию R)
        AuraConfig.auraBind = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.optimizator.toggle",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_R,
                CATEGORY
        ));

        // Перехват сообщений чата
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String msg = message.trim();
            Minecraft mc = Minecraft.getInstance();

            // 1. Управление записью нейросети
            if (msg.equalsIgnoreCase("aura record start")) {
                AimRecorder.startRecording();
                if (mc.player != null) {
                    mc.player.sendSystemMessage(Component.literal("§a[Neuro] Запись начата. Идите в PvP."));
                }
                return false;
            }

            if (msg.equalsIgnoreCase("aura record stop")) {
                AimRecorder.stopRecording();
                if (mc.player != null) {
                    mc.player.sendSystemMessage(Component.literal("§c[Neuro] Запись остановлена."));
                }
                return false;
            }

            if (msg.equalsIgnoreCase("aura record clear")) {
                AimRecorder.clearAll();
                if (mc.player != null) {
                    mc.player.sendSystemMessage(Component.literal("§c[Neuro] Все паттерны удалены. Начните обучение заново."));
                    mc.player.playSound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.5f, 0.5f);
                }
                return false;
            }

            // 2. Смена бинда
            if (msg.toLowerCase().startsWith("aura bind ")) {
                String keyName = msg.substring("aura bind ".length()).trim().toUpperCase();
                int keyCode = getKeyCode(keyName);
                if (keyCode != -1) {
                    AuraConfig.auraBind.setKey(InputConstants.Type.KEYBOARD.getOrCreate(keyCode));
                    KeyMapping.resetMapping(); // Обязательно, чтобы бинд применился без перезапуска
                    mc.options.save();
                    if (mc.player != null) {
                        mc.player.sendSystemMessage(Component.literal("§a[Optimizator] Бинд изменён на: " + keyName));
                    }
                } else if (mc.player != null) {
                    mc.player.sendSystemMessage(Component.literal("§c[Optimizator] Неизвестная клавиша!"));
                }
                return false;
            }

            // 3. Настройка индикатора атаки (например, aura attack 87-93)
            if (msg.toLowerCase().startsWith("aura attack ")) {
                try {
                    String[] parts = msg.substring("aura attack ".length()).trim().split("-");
                    if (parts.length == 2) {
                        float min = Float.parseFloat(parts[0]) / 100f;
                        float max = Float.parseFloat(parts[1]) / 100f;
                        AuraConfig.attackMinIndicator = Math.max(0, Math.min(1, min));
                        AuraConfig.attackMaxIndicator = Math.max(0, Math.min(1, max));
                        if (mc.player != null) {
                            mc.player.sendSystemMessage(Component.literal("§a[Optimizator] Индикатор: " + parts[0] + "%-" + parts[1] + "%"));
                        }
                    }
                } catch (Exception ignored) {}
                return false;
            }

            // 4. Очистка визуального чата
            if (msg.equalsIgnoreCase("clear log")) {
                if (mc.gui != null && mc.gui.hud != null) {
                    mc.gui.hud.getChat().clearMessages(true);
                }
                return false;
            }

            // 5. Старые команды в скобках (например, (client off))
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
                return false; // Блокируем любые другие команды в скобках
            }

            return true; // Остальные сообщения пропускаем на сервер
        });
    }

    // Маппинг клавиш (включая русскую раскладку)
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
