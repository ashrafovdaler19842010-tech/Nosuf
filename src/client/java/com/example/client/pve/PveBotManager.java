package com.example.client.pve;

import com.example.client.config.PveBotConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ContainerInput;

public class PveBotManager {
    public enum State { IDLE, WARP_CRAFT, OPEN_SHOP, BUY_EMERALDS_1, BUY_EMERALDS_2, BUY_EMERALDS_3, DONE_BUYING }
    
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

        // Проверка на модератора (работает только если бот ничего не делает)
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

        switch (state) {
            case WARP_CRAFT:
                mc.player.connection.sendCommand("an" + PveBotConfig.craftAnarchy);
                state = State.OPEN_SHOP;
                nextActionTime = System.currentTimeMillis() + 1500; // Ждем 1.5 сек после ТП
                break;
                
            case OPEN_SHOP:
                mc.player.connection.sendCommand("shop");
                nextActionTime = System.currentTimeMillis() + 1000; // Ждем 1 сек открытия меню
                // Ждем, пока откроется экран, потом кликаем
                if (screen != null) {
                    // Кликаем по 20 слоту (Магазин за деньги)
                    clickSlot(20);
                    state = State.BUY_EMERALDS_1;
                    nextActionTime = System.currentTimeMillis() + 300;
                }
                break;
                
            case BUY_EMERALDS_1:
                if (screen != null) {
                    clickSlot(15, 0, ContainerInput.QUICK_MOVE); // Shift+Клик (покупка стака)
                    state = State.BUY_EMERALDS_2;
                    nextActionTime = System.currentTimeMillis() + 200;
                }
                break;

            case BUY_EMERALDS_2:
                if (screen != null) {
                    clickSlot(15, 0, ContainerInput.QUICK_MOVE);
                    state = State.BUY_EMERALDS_3;
                    nextActionTime = System.currentTimeMillis() + 200;
                }
                break;

            case BUY_EMERALDS_3:
                if (screen != null) {
                    clickSlot(15, 0, ContainerInput.QUICK_MOVE);
                    state = State.DONE_BUYING;
                    nextActionTime = System.currentTimeMillis() + 200;
                }
                break;

            case DONE_BUYING:
                if (screen != null) {
                    mc.player.closeContainer(); // Нажимаем E
                    state = State.IDLE; // Пока просто останавливаемся (тут будет крафт)
                    mc.player.sendSystemMessage(Component.literal("§a[PVE] Изумруды куплены! Готов к крафту."));
                }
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
