package com.example.client;

import com.example.client.config.AuraConfig;
import com.example.client.modules.KillAuraBrain;
import com.example.client.modules.KillAuraClicker;
import com.example.client.modules.TargetManager;
import com.example.client.modules.TriggerBotBrain;
import com.example.client.modules.TriggerBotClicker;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import org.lwjgl.glfw.GLFW;

public class TemplateModClient implements ClientModInitializer {

    // Храним код клавиши для триггер-бота (по умолчанию не задан)
    public static int triggerBotKey = -1;
    
    // Для отслеживания нажатия средней кнопки мыши (чтобы не спамило каждый тик)
    private static boolean wasMiddleClickPressed = false;

    @Override
    public void onInitializeClient() {
        // --- РЕГИСТРАЦИЯ КЛАВИШИ ДЛЯ KILLAURA ---
        // Регистрируем клавишу (по умолчанию R)
        AuraConfig.auraBind = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.killaura.toggle",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_R,
                "category.killaura"
        ));

        // --- ПЕРЕХВАТ ЧАТА ДЛЯ КОМАНД ---
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String msg = message.trim();
            Minecraft mc = Minecraft.getInstance();

            // 1. Команда для бинда ауры: aura bind (клавиша)
            if (msg.toLowerCase().startsWith("aura bind ")) {
                String keyName = msg.substring("aura bind ".length()).trim().toUpperCase();
                int keyCode = getKeyCode(keyName);
                
                if (keyCode != -1) {
                    // В Fabric API 1.21+ мы можем просто обновить KeyMapping
                    AuraConfig.auraBind.setKey(InputConstants.Type.KEYSYM.getOrCreate(keyCode));
                    mc.options.save(); // Сохраняем конфиг
                    if (mc.player != null) {
                        mc.player.sendSystemMessage(Component.literal("§a[KillAura] Бинд изменён на: " + keyName));
                    }
                } else {
                    if (mc.player != null) {
                        mc.player.sendSystemMessage(Component.literal("§c[KillAura] Неизвестная клавиша!"));
                    }
                }
                return false; // Блокируем отправку в чат
            }

            // 2. Старые команды в скобках ( )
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
                    } else {
                        if (mc.player != null) {
                            mc.player.sendSystemMessage(Component.literal("§c[Optimizer] Неизвестная клавиша!"));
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
                
                return false; // Блокируем любые команды в скобках
            }
            return true;
        });

        // --- ТИК ОБРАБОТКИ ---
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.level == null) return;

            // --- 1. ВКЛЮЧЕНИЕ/ВЫКЛЮЧЕНИЕ KILLAURA ПО БИНДУ ---
            while (AuraConfig.auraBind.consumeClick()) {
                AuraConfig.enabled = !AuraConfig.enabled;
                String status = AuraConfig.enabled ? "§aВКЛЮЧЕНА" : "§cВЫКЛЮЧЕНА";
                client.player.sendSystemMessage(Component.literal("§8[§6KillAura§8] §fСтатус: " + status));
                
                if (!AuraConfig.enabled) {
                    TargetManager.reset(); // Сбрасываем цель при выключении
                }
            }

            // --- 2. ДОБАВЛЕНИЕ В ДРУЗЬЯ (СРЕДНЯЯ КНОПКА МЫШИ) ---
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

            // --- 3. ЛОГИКА KILLAURA ---
            // Мозг думает и выставляет флаг shouldClick, кликер моментально бьёт
            KillAuraBrain.tick();
            KillAuraClicker.click();

            // --- 4. ЛОГИКА СТАРОГО TRIGGERBOTA (если он тебе нужен) ---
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

    // Хардкод-маппинг клавиш (включая русскую раскладку)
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
