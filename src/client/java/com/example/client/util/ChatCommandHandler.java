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

    // Создаем категорию для настроек управления (требуется в 26.3)
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
            Identifier.fromNamespaceAndPath("nosuf", "killaura")
    );

    public static void init() {
        // Инициализация бинда (по умолчанию R)
        AuraConfig.auraBind = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.killaura.toggle",
                InputConstants.Type.KEYBOARD,
                InputConstants.KEY_R,
                CATEGORY
        ));

        // Перехват сообщений чата
        ClientSendMessageEvents.ALLOW_CHAT.register(message -> {
            String msg = message.trim();
            Minecraft mc = Minecraft.getInstance();

            // 1. Команда: aura bind <клавиша>
            if (msg.toLowerCase().startsWith("aura bind ")) {
                String keyName = msg.substring("aura bind ".length()).trim().toUpperCase();
                int keyCode = getKeyCode(keyName);

                if (keyCode != -1) {
                    AuraConfig.auraBind.setKey(InputConstants.Type.KEYBOARD.getOrCreate(keyCode));
                    // ВАЖНО: Сбрасываем маппинг, чтобы игра подхватила новую клавишу без перезапуска
                    KeyMapping.resetMapping();
                    mc.options.save();
                    
                    if (mc.player != null) {
                        mc.player.sendSystemMessage(Component.literal("§a[KillAura] Бинд изменён на: " + keyName));
                    }
                } else if (mc.player != null) {
                    mc.player.sendSystemMessage(Component.literal("§c[KillAura] Неизвестная клавиша!"));
                }
                return false; // Блокируем отправку в чат сервера
            }

            // 2. Команда: clear log
            if (msg.equalsIgnoreCase("clear log")) {
                if (mc.gui != null) {
                    // Очищаем видимый чат
                    mc.gui.getChat().clearMessages(true);
                    // Очищаем историю недавних сообщений (стрелка вверх)
                    try {
                        mc.gui.getChat().getRecentChat().clear();
                    } catch (Exception ignored) {}
                }
                
                if (mc.player != null) {
                    mc.player.sendSystemMessage(Component.literal("§a[KillAura] Чат и логи успешно очищены."));
                }
                return false; // Блокируем отправку в чат сервера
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
