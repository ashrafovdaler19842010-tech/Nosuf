package com.example.client.pve;

import com.example.client.config.PveBotConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ContainerInput;

public class PveBotManager {
    public enum State { 
        IDLE, WARP_CRAFT, OPEN_SHOP, CLICK_20, BUY_1, BUY_2, BUY_3, CLOSE_INV, OPEN_CRAFT 
    }
    
    public static State state = State.IDLE;
    public static boolean isRunning = false;
    public static long nextActionTime = 0;

    public static void start() {
        isRunning = true;
        state = State.WARP_CRAFT;
        nextActionTime = System.currentTimeMillis();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            PveBotConfig.lastX = mc.player.getX();
            PveBotConfig.lastY = mc.player.getY();
            PveBotConfig.lastZ = mc.player.getZ();
        }
    }

    public static void stop() {
        isRunning = false;
        state = State.IDLE;
    }

    public static void tick() {
        if (!isRunning) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        // Защита от телепорта (только в IDLE)
        if (state == State.IDLE) {
            double distSq = Math.pow(mc.player.getX() - PveBotConfig.lastX, 2) + 
                            Math.pow(mc.player.getZ() - PveBotConfig.lastZ, 2);
            if (distSq > 100 && System.currentTimeMillis() > PveBotConfig.hubTimer) {
                mc.player.connection.sendCommand("hub");
                PveBotConfig.hubTimer = System.currentTimeMillis() + 15 * 60 * 1000;
                stop();
                mc.player.sendSystemMessage(Component.literal("§c[PVE] Телепорт! Уходим в хаб на 15 минут."));
                return;
            }
        }

        if (System.currentTimeMillis() < nextActionTime) return;

        Screen screen = mc.gui.screen();
        String title = (screen != null) ? screen.getTitle().getString() : "";

        switch (state) {
            case WARP_CRAFT:
                mc.player.connection.sendCommand("an" + PveBotConfig.craftAnarchy);
                state = State.OPEN_SHOP;
                nextActionTime = System.currentTimeMillis() + 2000; // Ждем 2 сек телепорта
                break;
                
            case OPEN_SHOP:
                mc.player.connection.sendCommand("shop");
                state = State.CLICK_20;
                nextActionTime = System.currentTimeMillis() + 1000; // Ждем 1 сек открытия меню
                break;
                
            case CLICK_20:
                if (title.contains("МЕНЮ МАГАЗИНОВ")) {
                    clickSlot(20);
                    state = State.BUY_1;
                    nextActionTime = System.currentTimeMillis() + 500; // Ждем 0.5 сек открытия магазина
                }
                break;
                
            case BUY_1:
                if (title.contains("МАГАЗИН")) {
                    clickSlot(15, 0, ContainerInput.QUICK_MOVE); // Shift+ЛКМ
                    state = State.BUY_2;
                    nextActionTime = System.currentTimeMillis() + 200; // Задержка 200мс
                }
                break;

            case BUY_2:
                if (title.contains("МАГАЗИН")) {
                    clickSlot(15, 0, ContainerInput.QUICK_MOVE);
                    state = State.BUY_3;
                    nextActionTime = System.currentTimeMillis() + 200;
                }
                break;

            case BUY_3:
                if (title.contains("МАГАЗИН")) {
                    clickSlot(15, 0, ContainerInput.QUICK_MOVE);
                    state = State.CLOSE_INV;
                    nextActionTime = System.currentTimeMillis() + 200;
                }
                break;

            case CLOSE_INV:
                // Закрываем инвентарь (нажимаем E)
                mc.player.closeContainer();
                state = State.OPEN_CRAFT;
                nextActionTime = System.currentTimeMillis() + 500;
                break;

            case OPEN_CRAFT:
                // Симулируем ПКМ (Right Click), чтобы открыть верстак
                // (Ты должен смотреть на верстак в этот момент)
                mc.options.useKey.setDown(true);
                // В следующем тике отпустим (через 50мс)
                state = State.IDLE; // Пока остановимся тут, чтобы ты проверил
                nextActionTime = System.currentTimeMillis() + 50;
                mc.player.sendSystemMessage(Component.literal("§a[PVE] Изумруды куплены. Нажми ПКМ по верстаку (тест)."));
                break;
        }
    }

    private static void clickSlot(int slot) {
        clickSlot(slot, 0, ContainerInput.PICKUP);
    }

    private static void clickSlot(int slot, int button, ContainerInput input) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameMode != null && mc.player != null && mc.player.containerMenu != null) {
            mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, slot, button, input, mc.player);
        }
    }
}
