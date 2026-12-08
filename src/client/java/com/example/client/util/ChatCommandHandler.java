package com.example.client;

import com.example.client.config.AuraConfig;
import com.example.client.util.ChatCommandHandler;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;

public class TemplateModClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        // 1. Регистрируем клавишу по умолчанию (например, R)
        AuraConfig.auraBind = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.killaura.toggle", // Название в настройках управления
                InputUtil.Type.KEYSYM,
                org.lwjgl.glfw.GLFW.GLFW_KEY_R, // По умолчанию R
                "category.killaura" // Категория
        ));

        // 2. Инициализируем обработчик чата
        ChatCommandHandler.init();

        // 3. Обработка нажатия клавиши (вкл/выкл ауры)
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (AuraConfig.auraBind == null) return;

            // Проверяем, была ли нажата клавиша
            while (AuraConfig.auraBind.wasPressed()) {
                AuraConfig.enabled = !AuraConfig.enabled;
                
                // Отправляем сообщение в чат (только локально, не на сервер)
                if (client.player != null) {
                    String status = AuraConfig.enabled ? "§aВКЛЮЧЕНА" : "§cВЫКЛЮЧЕНА";
                    client.player.sendMessage(Text.literal("§8[§6KillAura§8] §fСтатус: " + status), true);
                }
            }
        });
    }
}
