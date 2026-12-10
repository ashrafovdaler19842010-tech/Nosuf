package com.example.client.pve;

import com.example.client.config.PveBotConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class PveBotManager {
    public enum State { IDLE, WARP_CRAFT, OPEN_SHOP, BUY_EMERALDS, WAIT_TELEPORT }
    
    public static State state = State.IDLE;
    public static boolean isRunning = false;
    public static long nextActionTime = 0;

    public static void start() {
        isRunning = true;
        state = State.WARP_CRAFT;
        nextActionTime = System.currentTimeMillis();
        PveBotConfig.lastX = Minecraft.getInstance().player.getX();
        PveBotConfig.lastY = Minecraft.getInstance().player.getY();
        PveBotConfig.lastZ = Minecraft.getInstance().player.getZ();
    }

    public static void stop() {
        isRunning = false;
        state = State.IDLE;
    }

    public static void tick() {
        if (!isRunning) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        // 1. Защита от модератора (Резкая смена координат)
        double distSq = Math.pow(mc.player.getX() - PveBotConfig.lastX, 2) + 
                        Math.pow(mc.player.getZ() - PveBotConfig.lastZ, 2);
        if (distSq > 100 && System.currentTimeMillis() > PveBotConfig.hubTimer) { // Если телепортировало > 10 блоков
            mc.player.connection.sendCommand("hub");
            PveBotConfig.hubTimer = System.currentTimeMillis() + 15 * 60 * 1000; // Ждем 15 минут
            stop();
            mc.player.sendSystemMessage(Component.literal("§c[PVE] Обнаружен телепорт! Уходим в хаб на 15 минут."));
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
                // После телепорта открываем магазин
                mc.player.connection.sendCommand("shop");
                state = State.OPEN_SHOP;
                nextActionTime = System.currentTimeMillis() + 1000; // Ждем открытия меню
                break;
                
            case OPEN_SHOP:
                if (mc.screen != null && mc.screen.getTitle().getString().contains("МЕНЮ МАГАЗИНОВ")) {
                    // Кликаем на 20 слот
                    clickSlot(20);
                    state = State.BUY_EMERALDS;
                    nextActionTime = System.currentTimeMillis() + 500;
                }
                break;
                
            case BUY_EMERALDS:
                if (mc.screen != null && mc.screen.getTitle().getString().contains("МАГАЗИН")) {
                    // Кликаем Shift+ЛКМ по 15 слоту (покупка 1 стака)
                    clickSlot(15, 0, 1); // 1 = Shift+Click
                    nextActionTime = System.currentTimeMillis() + 200;
                    // Тут нужна логика проверки: купили 3 раза или нет
                }
                break;
        }
    }

    private static void clickSlot(int slot) {
        clickSlot(slot, 0, 0);
    }

    private static void clickSlot(int slot, int button, int clickType) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameMode != null && mc.player != null) {
            // 0 = PICKUP, 1 = QUICK_MOVE (Shift)
            mc.gameMode.handleInventoryMouseClick(mc.player.containerMenu.containerId, slot, button, 
                clickType == 1 ? net.minecraft.world.inventory.ClickType.QUICK_MOVE : net.minecraft.world.inventory.ClickType.PICKUP, mc.player);
        }
    }
}
