package com.example.client.modules;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

public class ClickSimulator {
    public static void simulateLeftClick() {
        // В 26.3 для эмуляции клика создаем ключ через Type.MOUSE
        InputConstants.Key leftClickKey = InputConstants.Type.MOUSE.getOrCreate(InputConstants.MOUSE_BUTTON_LEFT);
        KeyMapping.click(leftClickKey);
    }
}
