package com.example.client;

import com.example.client.modules.TriggerBotBrain;
import com.example.client.modules.TriggerBotClicker;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class TemplateModClient implements ClientModInitializer {

    // Храним код клавиши для триггер-бота (по умолчанию не задан)
    public static int triggerBotKey = -1;

    @Override
    public void onInitializeClient() {
        // --- ПЕРЕХВАТ ЧАТА ДЛЯ КОМАНД ---
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String msg = message.trim();
            if (msg.startsWith("(") && msg.endsWith(")")) {
                String cmd = msg.substring(1, msg.length() - 1).trim();
                String[] args = cmd.split(" ");
                Minecraft mc = Minecraft.getInstance();

                // Команда: (client off)
                if (args.length >= 2 && args[0].equalsIgnoreCase("client") && args[1].equalsIgnoreCase("off")) {
                    TriggerBotBrain.enabled = false;
                    // Сюда позже добавим выключение других модулей
                    mc.player.sendSystemMessage(Component.literal("§c[Optimizer] Все модули выключены."));
                    return false; // Отменяем отправку в чат сервера
                }

                // Команда: (bind triggerbot Ч)
                if (args.length >= 3 && args[0].equalsIgnoreCase("bind") && args[1].equalsIgnoreCase("triggerbot")) {
                    int keyCode = getKeyCode(args[2]);
                    if (keyCode != -1) {
                        triggerBotKey = keyCode;
                        mc.player.sendSystemMessage(Component.literal("§a[Optimizer] Триггер-бот забинжен на: " + args[2].toUpperCase()));
                    } else {
                        mc.player.sendSystemMessage(Component.literal("§c[Optimizer] Неизвестная клавиша!"));
                    }
                    return false;
                }

                // Команда: (triggerbot onlycrit on/off)
                if (args.length >= 3 && args[0].equalsIgnoreCase("triggerbot") && args[1].equalsIgnoreCase("onlycrit")) {
                    TriggerBotBrain.onlyCrit = args[2].equalsIgnoreCase("on");
                    mc.player.sendSystemMessage(Component.literal("§e[Optimizer] Криты: " + (TriggerBotBrain.onlyCrit ? "ВКЛ" : "ВЫКЛ")));
                    return false;
                }
                
                return false; // Блокируем любые команды в скобках
            }
            return true;
        });

        // --- ТИК ОБРАБОТКИ КЛИКОВ ---
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null) return;

            // Если бинд задан, проверяем нажатие клавиши
            if (triggerBotKey != -1) {
                if (InputConstants.isKeyDown(triggerBotKey)) {
                    TriggerBotBrain.enabled = true;
                } else {
                    TriggerBotBrain.enabled = false; // Работает только пока зажата клавиша
                }
            }

            // Если мозг говорит "готов" — кликаем
            if (TriggerBotBrain.isReadyToAttack()) {
                TriggerBotClicker.click();
            }
        });
    }

    // Хардкод-маппинг клавиш (включая русскую раскладку)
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
            default -> -1;
        };
    }
}
