package com.example.client;

import com.example.client.config.AuraConfig;
import com.example.client.modules.TargetManager;
import com.example.client.modules.TriggerBotBrain;
import com.example.client.modules.TriggerBotClicker;
import com.example.client.util.ChatCommandHandler;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.lwjgl.glfw.GLFW;

public class TemplateModClient implements ClientModInitializer {

    public static int triggerBotKey = -1;
    private static boolean wasMiddleClickPressed = false;

    @Override
    public void onInitializeClient() {
        // Инициализируем команды и бинд
        ChatCommandHandler.init();

        // Оставляем старые команды в скобках ( ) для триггер-бота
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String msg = message.trim();
            Minecraft mc = Minecraft.getInstance();

            if (msg.startsWith("(") && msg.endsWith(")")) {
                String cmd = msg.substring(1, msg.length() - 1).trim();
                String[] args = cmd.split(" ");

                if (args.length >= 2 && args[0].equalsIgnoreCase("client") && args[1].equalsIgnoreCase("off")) {
                    TriggerBotBrain.enabled = false;
                    AuraConfig.enabled = false;
                    if (mc.player != null) {
                        mc.player.sendSystemMessage(Component.literal("§c[Optimizer] Все модули выключены."));
                    }
                    return false;
                }

                if (args.length >= 3 && args[0].equalsIgnoreCase("bind") && args[1].equalsIgnoreCase("triggerbot")) {
                    int keyCode = getKeyCode(args[2].toUpperCase());
                    if (keyCode != -1) {
                        triggerBotKey = keyCode;
                        if (mc.player != null) {
                            mc.player.sendSystemMessage(Component.literal("§a[Optimizer] Триггер-бот забинжен на: " + args[2].toUpperCase()));
                        }
                    }
                    return false;
                }

                if (args.length >= 3 && args[0].equalsIgnoreCase("triggerbot") && args[1].equalsIgnoreCase("onlycrit")) {
                    TriggerBotBrain.onlyCrit = args[2].equalsIgnoreCase("on");
                    if (mc.player != null) {
                        mc.player.sendSystemMessage(Component.literal("§e[Optimizer] Криты: " + (TriggerBotBrain.onlyCrit ? "ВКЛ" : "ВЫКЛ")));
                    }
                    return false;
                }
                return false;
            }
            return true;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) return;

            // Включение/выключение ауры
            while (AuraConfig.auraBind.consumeClick()) {
                AuraConfig.enabled = !AuraConfig.enabled;
                String status = AuraConfig.enabled ? "§aВКЛЮЧЕНА" : "§cВЫКЛЮЧЕНА";
                client.player.sendSystemMessage(Component.literal("§8[§6KillAura§8] §fСтатус: " + status));
                
                if (!AuraConfig.enabled) {
                    TargetManager.reset();
                    com.example.client.rotation.RotationManager.reset();
                }
            }

            // Добавление в друзья (средняя кнопка мыши)
            boolean isMiddleClick = InputConstants.isKeyDown(client.getWindow().getWindow(), GLFW.GLFW_MOUSE_BUTTON_MIDDLE);
            if (isMiddleClick && !wasMiddleClickPressed) {
                if (client.crosshairPickEntity instanceof Player player) {
                    String name = player.getName().getString();
                    if (AuraConfig.isFriend(name)) {
                        AuraConfig.removeFriend(name);
                        client.player.sendSystemMessage(Component.literal("§c[KillAura] Удалён из друзей: " + name));
                    } else {
                        AuraConfig.addFriend(name);
                        client.player.sendSystemMessage(Component.literal("§a[KillAura] Добавлен в друзья: " + name));
                    }
                }
            }
            wasMiddleClickPressed = isMiddleClick;

            // Логика триггер-бота
            if (triggerBotKey != -1) {
                if (InputConstants.isKeyDown(client.getWindow().getWindow(), triggerBotKey)) {
                    TriggerBotBrain.enabled = true;
                } else {
                    TriggerBotBrain.enabled = false; 
                }
            }

            if (TriggerBotBrain.isReadyToAttack()) {
                TriggerBotClicker.click();
            }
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
