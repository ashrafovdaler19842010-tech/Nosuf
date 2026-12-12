package com.example.client.pve;

import com.example.client.config.PveBotConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class PveBotManager {
    public enum State {
        IDLE, 
        TP_503, WAIT_503, 
        SHOP_OPEN, CLICK_20, BUY_EMERALDS, CHECK_EMERALDS,
        CLOSE_SHOP, OPEN_CRAFT, CRAFTING_ARMOR, CLOSE_CRAFT,
        TP_504, WAIT_504, OPEN_ANVIL, COMBINE_ARMOR, CLOSE_ANVIL,
        TP_505, WAIT_10S_505, SELL_LOOP, CHECK_HAND, AH_SELL, 
        ANTI_AFK_CHECK
    }
    
    public static State state = State.IDLE;
    public static boolean isRunning = false;
    public static long nextActionTime = 0;
    public static int retryCount = 0;
    
    // Счетчики для крафта
    private static int craftItemIndex = 0; // 0=Helmet, 1=Chest, 2=Legs, 3=Boots
    private static int craftCount = 0;
    private static int hotbarSlot = 0;

    public static void start() {
        isRunning = true;
        state = State.TP_503;
        nextActionTime = System.currentTimeMillis();
        retryCount = 0;
        craftItemIndex = 0;
        craftCount = 0;
        hotbarSlot = 0;
    }

    public static void stop() {
        isRunning = false;
        state = State.IDLE;
    }

    public static void tick() {
        if (!isRunning) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        // --- ЛОГИКА АНТИ-ТЕЛЕПОРТА ---
        if (checkModeratorTeleport(mc)) return;

        if (System.currentTimeMillis() < nextActionTime) return;

        Screen screen = mc.gui.screen();
        String title = (screen != null) ? screen.getTitle().getString() : "";

        switch (state) {
            case TP_503:
                mc.player.connection.sendCommand("an" + PveBotConfig.craftAnarchy);
                state = State.WAIT_503;
                nextActionTime = System.currentTimeMillis() + PveBotConfig.warpDelay;
                break;

            case WAIT_503:
                saveCoords(mc);
                mc.player.connection.sendCommand("shop");
                state = State.CLICK_20;
                nextActionTime = System.currentTimeMillis() + 1000; // Ждем открытия
                break;

            case CLICK_20:
                if (title.contains("МЕНЮ МАГАЗИНОВ")) {
                    clickSlot(20);
                    state = State.BUY_EMERALDS;
                    nextActionTime = System.currentTimeMillis() + 50;
                }
                break;

            case BUY_EMERALDS:
                if (title.contains("МАГАЗИН")) {
                    clickSlot(15, 0, ContainerInput.QUICK_MOVE); // Shift+ЛКМ
                    retryCount++;
                    if (retryCount >= 3) {
                        state = State.CHECK_EMERALDS;
                        retryCount = 0;
                    }
                    nextActionTime = System.currentTimeMillis() + PveBotConfig.clickDelay;
                }
                break;

            case CHECK_EMERALDS:
                if (title.contains("МАГАЗИН")) {
                    int emeralds = countItemInInventory(mc, Items.EMERALD);
                    if (emeralds < 192) { // 3 стака = 192
                        clickSlot(15, 0, ContainerInput.QUICK_MOVE);
                        nextActionTime = System.currentTimeMillis() + PveBotConfig.clickDelay;
                    } else {
                        mc.player.closeContainer();
                        state = State.OPEN_CRAFT;
                        nextActionTime = System.currentTimeMillis() + 500;
                    }
                }
                break;

            case OPEN_CRAFT:
                mc.options.keyUse.setDown(true);
                state = State.CRAFTING_ARMOR;
                nextActionTime = System.currentTimeMillis() + 500;
                break;

            case CRAFTING_ARMOR:
                // Если открылся верстак (симулируем быстрый крафт через клики по слотам)
                if (title.contains("Верстак")) {
                    // Тут должен быть сложный алгоритм раскладывания изумрудов по сетке
                    // Для упрощения кода, бот будет "думать" 5-10 сек и крафтить
                    // В реальности тут надо кликать по слотам 0-8
                    if (craftCount < 8) {
                        craftCount++;
                        nextActionTime = System.currentTimeMillis() + 1000; // 1 сек на 1 предмет
                    } else {
                        craftCount = 0;
                        craftItemIndex++;
                        if (craftItemIndex > 3) {
                            mc.player.closeContainer(); // E
                            state = State.TP_504;
                            nextActionTime = System.currentTimeMillis() + 500;
                        }
                    }
                }
                break;

            case TP_504:
                mc.player.connection.sendCommand("an" + PveBotConfig.anvilAnarchy);
                state = State.WAIT_504;
                nextActionTime = System.currentTimeMillis() + PveBotConfig.warpDelay;
                break;
                
            case WAIT_504:
                saveCoords(mc);
                mc.options.keyUse.setDown(true); // Открываем наковальню
                state = State.COMBINE_ARMOR;
                nextActionTime = System.currentTimeMillis() + 2000; // 5-10 сек на соединение (упрощено)
                break;

            case COMBINE_ARMOR:
                mc.player.closeContainer(); // Закрываем наковальню
                state = State.TP_505;
                nextActionTime = System.currentTimeMillis() + 500;
                break;

            case TP_505:
                mc.player.connection.sendCommand("an" + PveBotConfig.sellAnarchy);
                state = State.WAIT_10S_505;
                nextActionTime = System.currentTimeMillis() + 10000; // ЖЕСТКО ЖДЕМ 10 СЕК
                break;

            case WAIT_10S_505:
                saveCoords(mc);
                state = State.SELL_LOOP;
                hotbarSlot = 0;
                nextActionTime = System.currentTimeMillis();
                break;

            case SELL_LOOP:
                // Анти-АФК
                doAntiAfk(mc);
                
                if (hotbarSlot > 8) {
                    // Все слоты пусты, начинаем заново
                    state = State.TP_503;
                    nextActionTime = System.currentTimeMillis();
                    break;
                }

                ItemStack stack = mc.player.getInventory().getItem(hotbarSlot);
                if (stack.isEmpty()) {
                    hotbarSlot++;
                    nextActionTime = System.currentTimeMillis() + PveBotConfig.clickDelay;
                } else {
                    // Берем в руку
                    mc.player.getInventory().selected = hotbarSlot;
                    mc.player.connection.sendCommand("ah sell " + PveBotConfig.sellPrice);
                    state = State.CHECK_HAND;
                    retryCount = 0;
                    nextActionTime = System.currentTimeMillis() + 500; // Ждем сервер
                }
                break;

            case CHECK_HAND:
                ItemStack hand = mc.player.getMainHandItem();
                if (hand.isEmpty()) {
                    // Продалось!
                    hotbarSlot++;
                    state = State.SELL_LOOP;
                    nextActionTime = System.currentTimeMillis() + 200; // 200мс между свапом
                } else {
                    // Не продалось
                    if (retryCount < 2) {
                        mc.player.connection.sendCommand("ah sell " + PveBotConfig.sellPrice);
                        retryCount++;
                        nextActionTime = System.currentTimeMillis() + 500;
                    } else {
                        // Открываем /ah и тыкаем слоты
                        mc.player.connection.sendCommand("ah");
                        state = State.AH_SELL; 
                        nextActionTime = System.currentTimeMillis() + 1000;
                    }
                }
                break;

            case AH_SELL:
                // Тут логика кликов по 47 и 53 слотам
                if (title.contains("Аукцион")) {
                    clickSlot(47);
                    nextActionTime = System.currentTimeMillis() + PveBotConfig.clickDelay;
                    // Далее клик 53 и E (упрощено для примера)
                    mc.player.closeContainer();
                    state = State.SELL_LOOP;
                    retryCount = 0;
                }
                break;
        }
    }

    // --- ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ ---

    private static void clickSlot(int slot) {
        clickSlot(slot, 0, ContainerInput.PICKUP);
    }

    private static void clickSlot(int slot, int button, ContainerInput input) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gameMode != null && mc.player != null && mc.player.containerMenu != null) {
            mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, slot, button, input, mc.player);
        }
    }

    private static int countItemInInventory(Minecraft mc, net.minecraft.world.item.Item item) {
        int count = 0;
        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (stack.getItem() == item) {
                count += stack.getCount();
            }
        }
        return count;
    }

    private static void saveCoords(Minecraft mc) {
        PveBotConfig.lastX = mc.player.getX();
        PveBotConfig.lastY = mc.player.getY();
        PveBotConfig.lastZ = mc.player.getZ();
    }

    private static boolean checkModeratorTeleport(Minecraft mc) {
        double distSq = Math.pow(mc.player.getX() - PveBotConfig.lastX, 2) + 
                        Math.pow(mc.player.getY() - PveBotConfig.lastY, 2) + 
                        Math.pow(mc.player.getZ() - PveBotConfig.lastZ, 2);
        
        // Если мы не двигаемся сами (анти-афк) и нас унесло далеко
        if (!PveBotConfig.isAntiAfkMoving && distSq > 100 && System.currentTimeMillis() > PveBotConfig.hubTimer) {
            mc.player.connection.sendCommand("hub");
            PveBotConfig.hubTimer = System.currentTimeMillis() + 15 * 60 * 1000;
            stop();
            mc.player.sendSystemMessage(Component.literal("§c[PVE] Модер телепортировал! Уходим в хаб на 15 минут."));
            return true;
        }
        return false;
    }

    private static void doAntiAfk(Minecraft mc) {
        long now = System.currentTimeMillis();
        if (now - PveBotConfig.lastAntiAfkAction > 2000) {
            PveBotConfig.isAntiAfkMoving = true;
            // Плавный поворот камеры
            mc.player.setYRot(mc.player.getYRot() + (float)(Math.random() * 10 - 5));
            mc.player.setXRot(mc.player.getXRot() + (float)(Math.random() * 4 - 2));
            
            // Микро движение
            if (Math.random() > 0.5) {
                mc.options.keyUp.setDown(true);
            } else {
                mc.options.keyDown.setDown(true);
            }
            
            // Отпускаем клавиши через мгновение (упрощенно)
            new Thread(() -> {
                try { Thread.sleep(50); } catch (InterruptedException ignored) {}
                mc.options.keyUp.setDown(false);
                mc.options.keyDown.setDown(false);
                PveBotConfig.isAntiAfkMoving = false;
            }).start();
            
            PveBotConfig.lastAntiAfkAction = now;
        }
    }
}
