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
        TP_503, WAIT_503, OPEN_SHOP, CLICK_20, BUY_EMERALDS, CHECK_EMERALDS, CLOSE_SHOP,
        OPEN_CRAFT, CRAFTING_ARMOR, CLOSE_CRAFT,
        TP_504, WAIT_504, OPEN_ANVIL, COMBINE_ARMOR, CLOSE_ANVIL,
        TP_505, WAIT_10S_505, SELL_LOOP, CHECK_HAND, AH_SELL 
    }
    
    public static State state = State.IDLE;
    public static boolean isRunning = false;
    public static long nextActionTime = 0;
    
    private static int retryCount = 0;
    private static int hotbarSlot = 0;
    private static int craftCount = 0;

    public static void start() {
        isRunning = true;
        state = State.TP_503;
        nextActionTime = System.currentTimeMillis();
        retryCount = 0;
        hotbarSlot = 0;
        craftCount = 0;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            saveCoords(mc);
        }
    }

    public static void stop() {
        isRunning = false;
        state = State.IDLE;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.sendSystemMessage(Component.literal("§c[PVE] Бот остановлен."));
        }
    }

    public static void tick() {
        if (!isRunning) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        // 1. ПРОВЕРКА НА ТЕЛЕПОРТ МОДЕРОМ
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
                saveCoords(mc); // Сохраняем координаты после телепорта
                mc.player.connection.sendCommand("shop");
                state = State.OPEN_SHOP;
                nextActionTime = System.currentTimeMillis() + 1000; // Ждем меню
                break;

            case OPEN_SHOP:
                if (title.contains("МЕНЮ МАГАЗИНОВ")) {
                    clickSlot(20);
                    state = State.BUY_EMERALDS;
                    nextActionTime = System.currentTimeMillis() + 50; // Ждем открытия магазина
                }
                break;

            case BUY_EMERALDS:
                if (title.contains("МАГАЗИН")) {
                    clickSlot(15, 0, ContainerInput.QUICK_MOVE); // Shift+ЛКМ
                    state = State.CHECK_EMERALDS;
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
                mc.options.keyUse.setDown(true); // ПКМ
                state = State.CRAFTING_ARMOR;
                nextActionTime = System.currentTimeMillis() + 500;
                break;

            case CRAFTING_ARMOR:
                // Заглушка под крафт. В реальности тут нужно кликать по сетке крафта.
                if (title.contains("Верстак")) {
                    if (craftCount == 0) {
                        mc.player.sendSystemMessage(Component.literal("§a[PVE] Крафтим броню..."));
                    }
                    craftCount++;
                    // 8 шлемов, 8 нагрудников, 8 поножей, 8 ботинок. Ждем по 250мс на предмет.
                    if (craftCount < 32) {
                        nextActionTime = System.currentTimeMillis() + 250;
                    } else {
                        craftCount = 0;
                        mc.player.closeContainer(); // E
                        state = State.TP_504;
                        nextActionTime = System.currentTimeMillis() + 500;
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
                mc.options.keyUse.setDown(true); // ПКМ по наковальне
                state = State.COMBINE_ARMOR;
                nextActionTime = System.currentTimeMillis() + 2000; 
                break;

            case COMBINE_ARMOR:
                // Заглушка под наковальню. 5-10 сек на соединение.
                if (title.contains("Наковальня") || title.contains("Ремонт")) {
                    mc.player.sendSystemMessage(Component.literal("§a[PVE] Соединяем зачарования..."));
                    nextActionTime = System.currentTimeMillis() + 5000; 
                    mc.player.closeContainer(); // E
                    state = State.TP_505;
                }
                break;

            case TP_505:
                mc.player.connection.sendCommand("an" + PveBotConfig.sellAnarchy);
                state = State.WAIT_10S_505;
                // ЖЕСТКО ЖДЕМ 10 СЕКУНД (10000 мс), пока сервер разрешит /ah sell
                nextActionTime = System.currentTimeMillis() + 10000; 
                break;

            case WAIT_10S_505:
                saveCoords(mc); // Сохраняем точку на 505 анке
                state = State.SELL_LOOP;
                nextActionTime = System.currentTimeMillis();
                break;

            case SELL_LOOP:
                doAntiAfk(mc); // Крутим головой, пока ищем что продать
                
                if (hotbarSlot > 8) {
                    // Все 8 слотов пусты, идем по новой
                    hotbarSlot = 0;
                    state = State.TP_503;
                    nextActionTime = System.currentTimeMillis() + 1000;
                    break;
                }

                ItemStack stack = mc.player.getInventory().getItem(hotbarSlot);
                if (stack.isEmpty()) {
                    hotbarSlot++;
                    nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay;
                } else {
                    // Берем предмет в руку
                    mc.player.getInventory().selected = hotbarSlot;
                    mc.player.connection.sendCommand("ah sell " + PveBotConfig.sellPrice);
                    state = State.CHECK_HAND;
                    retryCount = 0;
                    nextActionTime = System.currentTimeMillis() + 500; // Ждем ответа сервера
                }
                break;

            case CHECK_HAND:
                ItemStack hand = mc.player.getMainHandItem();
                if (hand.isEmpty()) {
                    // Предмет продался
                    hotbarSlot++;
                    state = State.SELL_LOOP;
                    nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay;
                } else {
                    // Не продался
                    if (retryCount < 2) {
                        mc.player.connection.sendCommand("ah sell " + PveBotConfig.sellPrice);
                        retryCount++;
                        nextActionTime = System.currentTimeMillis() + 500;
                    } else {
                        // 2 раза не продалось, открываем /ah
                        mc.player.connection.sendCommand("ah");
                        state = State.AH_SELL;
                        nextActionTime = System.currentTimeMillis() + 1000;
                    }
                }
                break;

            case AH_SELL:
                // Ищем меню аукциона и тыкаем слоты подтверждения
                if (title.contains("Аукцион") || title.contains("AH")) {
                    clickSlot(47); // Твой слот
                    nextActionTime = System.currentTimeMillis() + PveBotConfig.clickDelay;
                    
                    clickSlot(53); // Твой слот
                    mc.player.closeContainer(); // E
                    
                    state = State.SELL_LOOP;
                    retryCount = 0;
                    nextActionTime = System.currentTimeMillis() + 500;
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
        
        // Если анти-афк двигает бота, мы обновляем "якорь", чтобы он не паниковал
        if (PveBotConfig.isAntiAfkMoving) {
            PveBotConfig.lastX = mc.player.getX();
            PveBotConfig.lastY = mc.player.getY();
            PveBotConfig.lastZ = mc.player.getZ();
            return false;
        }

        // Порог 50 блоков (2500 в квадрате). Если дальше - это модер.
        if (distSq > 2500 && System.currentTimeMillis() > PveBotConfig.hubTimer) {
            mc.player.connection.sendCommand("hub");
            PveBotConfig.hubTimer = System.currentTimeMillis() + 15 * 60 * 1000;
            stop();
            mc.player.sendSystemMessage(Component.literal("§c[PVE] Телепорт модером! В хабе на 15 минут."));
            return true;
        }
        return false;
    }

    private static void doAntiAfk(Minecraft mc) {
        long now = System.currentTimeMillis();
        if (now - PveBotConfig.lastAntiAfkAction > 2000) {
            PveBotConfig.isAntiAfkMoving = true;
            
            // Плавные повороты камеры (не сбивают координаты)
            mc.player.setYRot(mc.player.getYRot() + (float)(Math.random() * 10 - 5));
            mc.player.setXRot(mc.player.getXRot() + (float)(Math.random() * 4 - 2));
            
            // Микро движения WASD (если нужно, чтобы не кикало)
            // Если сервер не требует ходьбы, этот блок можно удалить
            boolean moveForward = Math.random() > 0.5;
            if (moveForward) mc.options.keyUp.setDown(true);
            else mc.options.keyDown.setDown(true);
            
            new Thread(() -> {
                try { Thread.sleep(50); } catch (InterruptedException ignored) {}
                mc.options.keyUp.setDown(false);
                mc.options.keyDown.setDown(false);
                
                // После того как подвигались, обновляем якорь
                PveBotConfig.lastX = mc.player.getX();
                PveBotConfig.lastY = mc.player.getY();
                PveBotConfig.lastZ = mc.player.getZ();
                PveBotConfig.isAntiAfkMoving = false;
            }).start();
            
            PveBotConfig.lastAntiAfkAction = now;
        }
    }
}
