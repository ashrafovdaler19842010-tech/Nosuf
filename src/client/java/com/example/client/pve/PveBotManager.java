package com.example.client.pve;

import com.example.client.config.PveBotConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ContainerInput;

public class PveBotManager {
    public enum State { IDLE, WARP_CRAFT, WAIT_TELEPORT, OPEN_SHOP, BUY_EMERALDS }
    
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

        // 1. Защита от модератора (резкая смена координат)
        double distSq = Math.pow(mc.player.getX() - PveBotConfig.lastX, 2) + 
                        Math.pow(mc.player.getZ() - PveBotConfig.lastZ, 2);
        if (distSq > 100 && System.currentTimeMillis() > PveBotConfig.hubTimer) {
            mc.player.connection.sendCommand("hub");
            PveBotConfig.hubTimer = System.currentTimeMillis() + 15 * 60 * 1000;
            stop();
            mc.player.sendSystemMessage(Component.literal("§c[PVE] Телепорт! Уходим в хаб на 15 минут."));
            return;
        }

        if (System.currentTimeMillis() < nextActionTime) return;

        // 2. Машина состояний
        switch (state) {
            case WARP_CRAFT:
                mc.player.connection.sendCommand("an" + PveBotConfig.craftAnarchy);
                state = State.WAIT_TELEPORT;
                nextActionTime = System.currentTimeMillis() + PveBotConfig.warpDelay;
                break;
                
            case WAIT_TELEPORT:
                mc.player.connection.sendCommand("shop");
                state = State.OPEN_SHOP;
                nextActionTime = System.currentTimeMillis() + 1000;
                break;
                
            case OPEN_SHOP:
                // Получаем текущий экран через mc.gui.screen()
                Screen screen = mc.gui.screen();
                if (screen != null && screen.getTitle().getString().contains("МЕНЮ МАГАЗИНОВ")) {
                    clickSlot(20);
                    state = State.BUY_EMERALDS;
                    nextActionTime = System.currentTimeMillis() + 500;
                }
                break;
                
            case BUY_EMERALDS:
                Screen screen2 = mc.gui.screen();
                if (screen2 != null && screen2.getTitle().getString().contains("МАГАЗИН")) {
                    // Shift-клик (QUICK_MOVE)
                    clickSlot(15, 0, ContainerInput.QUICK_MOVE);
                    nextActionTime = System.currentTimeMillis() + 200;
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
