package com.example.client.pve;

import com.example.client.config.PveBotConfig;
import com.example.client.mixin.InventoryAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.SwingAnimation;

public class PveBotManager {
    public enum State { 
        IDLE, 
        TP_503, WAIT_503, 
        OPEN_SHOP, WAIT_MENU_1, WAIT_MENU_2, 
        BUY_EMERALDS, 
        OPEN_CRAFT, CRAFTING_ARMOR, 
        TP_504, WAIT_504, COMBINE_ARMOR, 
        TP_505, WAIT_10S_505, SELL_LOOP, CHECK_HAND, AH_SELL 
    }
    
    public static State state = State.IDLE;
    public static boolean isRunning = false;
    public static long nextActionTime = 0;
    
    private static int retryCount = 0;
    private static int shopRetry = 0;
    private static int hotbarSlot = 0;
    private static int craftCount = 0;

    public static void start() {
        isRunning = true;
        state = State.TP_503;
        nextActionTime = System.currentTimeMillis();
        retryCount = 0;
        shopRetry = 0;
        hotbarSlot = 0;
        craftCount = 0;
        PveBotConfig.isTeleporting = true;
        PveBotConfig.antiAfkFreezeUntil = System.currentTimeMillis() + 3000; // Заморозка 3 сек
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) saveCoords(mc);
    }

    public static void stop() {
        isRunning = false;
        state = State.IDLE;
        PveBotConfig.isTeleporting = false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§c[PVE] Бот остановлен."));
    }

    public static void tick() {
        if (!isRunning) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        if (checkModeratorTeleport(mc)) return;
        if (System.currentTimeMillis() < nextActionTime) return;

        Screen screen = mc.gui.screen();

        switch (state) {
            case TP_503:
                mc.player.connection.sendCommand("an" + PveBotConfig.craftAnarchy);
                state = State.WAIT_503;
                PveBotConfig.isTeleporting = true;
                nextActionTime = System.currentTimeMillis() + PveBotConfig.warpDelay; 
                break;

            case WAIT_503:
                PveBotConfig.isTeleporting = false;
                PveBotConfig.antiAfkFreezeUntil = System.currentTimeMillis() + 3000; // 3 сек без движения
                saveCoords(mc);
                shopRetry = 0;
                mc.player.connection.sendCommand("shop");
                state = State.OPEN_SHOP;
                nextActionTime = System.currentTimeMillis() + 1000; 
                break;

            case OPEN_SHOP:
                if (screen != null) {
                    clickSlot(20);
                    state = State.WAIT_MENU_1;
                    nextActionTime = System.currentTimeMillis() + 1000; 
                } else {
                    shopRetry++;
                    if (shopRetry < 3) {
                        mc.player.connection.sendCommand("shop");
                        nextActionTime = System.currentTimeMillis() + 1000;
                    } else stop();
                }
                break;

            case WAIT_MENU_1:
                if (screen != null) {
                    state = State.WAIT_MENU_2;
                    nextActionTime = System.currentTimeMillis();
                } else nextActionTime = System.currentTimeMillis() + 100;
                break;

            case WAIT_MENU_2:
                if (findEmeraldSlot(mc) != -1) {
                    state = State.BUY_EMERALDS;
                    nextActionTime = System.currentTimeMillis();
                } else {
                    shopRetry++;
                    if (shopRetry > 30) { // Ждем до 3 сек
                        mc.player.closeContainer();
                        state = State.OPEN_CRAFT;
                        nextActionTime = System.currentTimeMillis() + 50;
                    } else nextActionTime = System.currentTimeMillis() + 100;
                }
                break;

            case BUY_EMERALDS:
                if (screen != null) {
                    // ТЕПЕРЬ СЧИТАЕМ И БУМАГУ, И НАСТОЯЩИЕ ИЗУМРУДЫ
                    int emeralds = countEmeraldsInInventory(mc);
                    
                    // ЛИМИТ 1.5 СТАКА (96 штук)
                    if (emeralds >= 96) {
                        mc.player.closeContainer();
                        state = State.OPEN_CRAFT;
                        nextActionTime = System.currentTimeMillis() + 50;
                    } else {
                        int slot = findEmeraldSlot(mc);
                        if (slot != -1) {
                            clickSlot(slot, 0, ContainerInput.QUICK_MOVE);
                            nextActionTime = System.currentTimeMillis() + 50; 
                        } else {
                            nextActionTime = System.currentTimeMillis() + 50;
                        }
                    }
                }
                break;

            case OPEN_CRAFT:
                mc.options.keyUse.setDown(true);
                state = State.CRAFTING_ARMOR;
                nextActionTime = System.currentTimeMillis() + 100;
                break;

            case CRAFTING_ARMOR:
                if (screen != null) {
                    if (craftCount == 0) {
                        mc.player.sendSystemMessage(Component.literal("§a[PVE] Крафтим броню (убедись, что сетка заполнена!)..."));
                    }
                    // Бот будет быстро кликать по слоту результата (0).
                    // ВАЖНО: Чтобы это работало, тебе нужно использовать мод на быстрый крафт (например, JEI) 
                    // или один раз закинуть предметы в сетку, чтобы сервер разрешил крафтить.
                    clickSlot(0, 0, ContainerInput.QUICK_MOVE);
                    craftCount++;
                    if (craftCount > 40) { 
                        craftCount = 0;
                        mc.player.closeContainer();
                        state = State.TP_504;
                        nextActionTime = System.currentTimeMillis() + 50;
                    } else nextActionTime = System.currentTimeMillis() + 50;
                }
                break;

            case TP_504:
                mc.player.connection.sendCommand("an" + PveBotConfig.anvilAnarchy);
                PveBotConfig.isTeleporting = true;
                state = State.WAIT_504;
                nextActionTime = System.currentTimeMillis() + PveBotConfig.warpDelay;
                break;

            case WAIT_504:
                PveBotConfig.isTeleporting = false;
                PveBotConfig.antiAfkFreezeUntil = System.currentTimeMillis() + 3000; // Заморозка
                saveCoords(mc);
                mc.options.keyUse.setDown(true); 
                state = State.COMBINE_ARMOR;
                nextActionTime = System.currentTimeMillis() + 1000; 
                break;

            case COMBINE_ARMOR:
                if (screen != null) {
                    // Пока что просто закрываем наковальню, чтобы не было багов с зависанием.
                    mc.player.closeContainer();
                    state = State.TP_505;
                    nextActionTime = System.currentTimeMillis() + 100;
                }
                break;

            case TP_505:
                mc.player.connection.sendCommand("an" + PveBotConfig.sellAnarchy);
                PveBotConfig.isTeleporting = true;
                state = State.WAIT_10S_505;
                nextActionTime = System.currentTimeMillis() + 10000; 
                break;

            case WAIT_10S_505:
                PveBotConfig.isTeleporting = false;
                PveBotConfig.antiAfkFreezeUntil = System.currentTimeMillis() + 3000; // Заморозка
                saveCoords(mc);
                state = State.SELL_LOOP;
                nextActionTime = System.currentTimeMillis();
                break;

            case SELL_LOOP:
                doAntiAfk(mc);
                if (hotbarSlot > 8) {
                    hotbarSlot = 0;
                    state = State.TP_503;
                    nextActionTime = System.currentTimeMillis() + 100;
                    break;
                }

                ItemStack stack = mc.player.getInventory().getItem(hotbarSlot);
                if (stack.isEmpty()) {
                    hotbarSlot++;
                    nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay;
                } else {
                    ((InventoryAccessor) mc.player.getInventory()).setSelectedSlot(hotbarSlot);
                    mc.player.connection.sendCommand("ah sell " + PveBotConfig.sellPrice);
                    state = State.CHECK_HAND;
                    retryCount = 0;
                    nextActionTime = System.currentTimeMillis() + 100;
                }
                break;

            case CHECK_HAND:
                ItemStack hand = mc.player.getMainHandItem();
                if (hand.isEmpty()) {
                    hotbarSlot++;
                    state = State.SELL_LOOP;
                    nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay;
                } else {
                    if (retryCount < 2) {
                        mc.player.connection.sendCommand("ah sell " + PveBotConfig.sellPrice);
                        retryCount++;
                        nextActionTime = System.currentTimeMillis() + 100;
                    } else {
                        mc.player.connection.sendCommand("ah");
                        state = State.AH_SELL;
                        nextActionTime = System.currentTimeMillis() + 300;
                    }
                }
                break;

            case AH_SELL:
                if (screen != null) {
                    clickSlot(47);
                    nextActionTime = System.currentTimeMillis() + 50;
                    clickSlot(53);
                    mc.player.closeContainer();
                    state = State.SELL_LOOP;
                    retryCount = 0;
                    nextActionTime = System.currentTimeMillis() + 100;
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
        if (mc.gameMode == null || mc.player == null || mc.player.containerMenu == null) return;
        if (slot < 0 || slot >= mc.player.containerMenu.slots.size()) return;
        
        ItemStack stack = mc.player.containerMenu.getSlot(slot).getItem();
        if (stack.isEmpty() && input == ContainerInput.QUICK_MOVE) return;

        mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, slot, button, input, mc.player);
    }

    private static boolean isCustomEmerald(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() != Items.PAPER) return false;
        CustomModelData cmd = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        return cmd != null && cmd.floats().contains(19.0f);
    }

    private static int findEmeraldSlot(Minecraft mc) {
        if (mc.player == null || mc.player.containerMenu == null) return -1;
        for (int i = 0; i < mc.player.containerMenu.slots.size(); i++) {
            if (isCustomEmerald(mc.player.containerMenu.getSlot(i).getItem())) return i;
        }
        return -1;
    }

    // ИСПРАВЛЕННЫЙ ПОДСЧЕТ: ТЕПЕРЬ СЧИТАЕТ И НАСТОЯЩИЕ, И БУМАЖНЫЕ ИЗУМРУДЫ
    private static int countEmeraldsInInventory(Minecraft mc) {
        int count = 0;
        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (stack.isEmpty()) continue;
            
            // Если это настоящий изумруд ИЛИ наша бумажка с CMD 19
            if (stack.getItem() == Items.EMERALD || isCustomEmerald(stack)) {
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
        if (PveBotConfig.isTeleporting || PveBotConfig.isAntiAfkMoving) {
            saveCoords(mc);
            return false;
        }
        double distSq = Math.pow(mc.player.getX() - PveBotConfig.lastX, 2) + 
                        Math.pow(mc.player.getY() - PveBotConfig.lastY, 2) + 
                        Math.pow(mc.player.getZ() - PveBotConfig.lastZ, 2);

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
        // ЗАМОРОЗКА 3 СЕКУНДЫ ПОСЛЕ ТЕЛЕПОРТА
        if (System.currentTimeMillis() < PveBotConfig.antiAfkFreezeUntil) {
            return; 
        }

        long now = System.currentTimeMillis();
        if (now - PveBotConfig.lastAntiAfkAction > 2000) {
            PveBotConfig.isAntiAfkMoving = true;
            mc.player.setYRot(mc.player.getYRot() + (float)(Math.random() * 10 - 5));
            mc.player.setXRot(mc.player.getXRot() + (float)(Math.random() * 4 - 2));
            
            boolean moveForward = Math.random() > 0.5;
            if (moveForward) mc.options.keyUp.setDown(true);
            else mc.options.keyDown.setDown(true);
            
            new Thread(() -> {
                try { Thread.sleep(50); } catch (InterruptedException ignored) {}
                mc.options.keyUp.setDown(false);
                mc.options.keyDown.setDown(false);
                PveBotConfig.lastX = mc.player.getX();
                PveBotConfig.lastY = mc.player.getY();
                PveBotConfig.lastZ = mc.player.getZ();
                PveBotConfig.isAntiAfkMoving = false;
            }).start();
            PveBotConfig.lastAntiAfkAction = now;
        }
    }
}
