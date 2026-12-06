package com.example.client.modules;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

public class TriggerBotClicker {
    public static void click() {
        // Имитируем нажатие ЛКМ (в 26.3 это делается через InputConstants.Type.MOUSE)
        InputConstants.Key leftClick = InputConstants.Type.MOUSE.getOrCreate(InputConstants.MOUSE_BUTTON_LEFT);
        KeyMapping.click(leftClick);
    }
}
