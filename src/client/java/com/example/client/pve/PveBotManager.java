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
        BUY_EMERALDS, CHECK_EMERALDS, 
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
    private static int buyAttempts = 0;
    private static int menuWaitCounter = 0;

    public static void start() {
        isRunning = true;
        state = State.TP_503;
        nextActionTime = System.currentTimeMillis();
        retryCount = 0;
        shopRetry = 0;
        hotbarSlot = 0;
        craftCount = 0;
        buyAttempts = 0;
        menuWaitCounter = 0;
        PveBotConfig.isTeleporting = true;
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
                saveCoords(mc);
                shopRetry = 0;
                mc.player.connection.sendCommand("shop");
                state = State.OPEN_SHOP;
                nextActionTime = System.currentTimeMillis() + 1500; 
                break;

            case OPEN_SHOP:
                if (screen != null) {
                    clickSlot(20);
                    state = State.WAIT_MENU_1;
                    menuWaitCounter = 0;
                    nextActionTime = System.currentTimeMillis() + 2000; 
                } else {
                    shopRetry++;
                    if (shopRetry < 3) {
                        mc.player.connection.sendCommand("shop");
                        nextActionTime = System.currentTimeMillis() + 1500;
                    } else {
                        stop();
                    }
                }
                break;

            case WAIT_MENU_1:
                if (screen != null) {
                    state = State.WAIT_MENU_2;
                    nextActionTime = System.currentTimeMillis();
                } else {
                    nextActionTime = System.currentTimeMillis() + 500;
                }
                break;

            case WAIT_MENU_2:
                int emeraldSlot = findEmeraldSlot(mc);
                if (emeraldSlot != -1) {
                    retryCount = 0;
                    buyAttempts = 0;
                    state = State.BUY_EMERALDS;
                    nextActionTime = System.currentTimeMillis();
                } else {
                    menuWaitCounter++;
                    if (menuWaitCounter > 15) { 
                        mc.player.sendSystemMessage(Component.literal("§c[PVE] Магазин так и не открылся. Пропускаем."));
                        mc.player.closeContainer();
                        state = State.OPEN_CRAFT;
                        nextActionTime = System.currentTimeMillis() + 500;
                    } else {
                        mc.player.setYRot(mc.player.getYRot() + (float)(Math.random() * 4 - 2));
                        nextActionTime = System.currentTimeMillis() + 1000; 
                    }
                }
                break;

            case BUY_EMERALDS:
                if (screen != null) {
                    int slot = findEmeraldSlot(mc);
                    if (slot != -1) {
                        // Кликаем Shift+ЛКМ
                        clickSlot(slot, 0, ContainerInput.QUICK_MOVE);
                        retryCount++;
                        if (retryCount >= 3) {
                            state = State.CHECK_EMERALDS;
                            retryCount = 0;
                            nextActionTime = System.currentTimeMillis() + 600; 
                        } else {
                            nextActionTime = System.currentTimeMillis() + 300; 
                        }
                    } else {
                         nextActionTime = System.currentTimeMillis() + 500;
                    }
                }
                break;

            case CHECK_EMERALDS:
                if (screen != null) {
                    // Считаем купленные "бумажные" изумруды
                    int count = countCustomEmeraldsInInventory(mc);
                    if (count < 192) { 
                        buyAttempts++;
                        if (buyAttempts > 15) {
                            mc.player.sendSystemMessage(Component.literal("§c[PVE] Не удается купить изумруды. Пропускаем."));
                            mc.player.closeContainer();
                            state = State.OPEN_CRAFT;
                            nextActionTime = System.currentTimeMillis() + 500;
                        } else {
                            state = State.BUY_EMERALDS; 
                            nextActionTime = System.currentTimeMillis();
                        }
                    } else {
                        buyAttempts = 0;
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
                if (screen != null) {
                    if (craftCount == 0) mc.player.sendSystemMessage(Component.literal("§a[PVE] Крафтим броню..."));
                    craftCount++;
                    if (craftCount < 32) {
                        nextActionTime = System.currentTimeMillis() + 250;
                    } else {
                        craftCount = 0;
                        mc.player.closeContainer();
                        state = State.TP_504;
                        nextActionTime = System.currentTimeMillis() + 500;
                    }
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
                saveCoords(mc);
                mc.options.keyUse.setDown(true); 
                state = State.COMBINE_ARMOR;
                nextActionTime = System.currentTimeMillis() + 2000; 
                break;

            case COMBINE_ARMOR:
                if (screen != null) {
                    mc.player.sendSystemMessage(Component.literal("§a[PVE] Соединяем зачарования..."));
                    nextActionTime = System.currentTimeMillis() + 5000; 
                    mc.player.closeContainer();
                    state = State.TP_505;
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
                saveCoords(mc);
                state = State.SELL_LOOP;
                nextActionTime = System.currentTimeMillis();
                break;

            case SELL_LOOP:
                doAntiAfk(mc);
                if (hotbarSlot > 8) {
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
                    ((InventoryAccessor) mc.player.getInventory()).setSelectedSlot(hotbarSlot);
                    mc.player.connection.sendCommand("ah sell " + PveBotConfig.sellPrice);
                    state = State.CHECK_HAND;
                    retryCount = 0;
                    nextActionTime = System.currentTimeMillis() + 500;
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
                        nextActionTime = System.currentTimeMillis() + 500;
                    } else {
                        mc.player.connection.sendCommand("ah");
                        state = State.AH_SELL;
                        nextActionTime = System.currentTimeMillis() + 1000;
                    }
                }
                break;

            case AH_SELL:
                if (screen != null) {
                    clickSlot(47);
                    nextActionTime = System.currentTimeMillis() + PveBotConfig.clickDelay;
                    clickSlot(53);
                    mc.player.closeContainer();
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
        if (mc.gameMode == null || mc.player == null || mc.player.containerMenu == null) return;
        if (slot < 0 || slot >= mc.player.containerMenu.slots.size()) return;
        
        ItemStack stack = mc.player.containerMenu.getSlot(slot).getItem();
        if (stack.isEmpty() && input == ContainerInput.QUICK_MOVE) return;

        mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
        mc.gameMode.handleContainerInput(mc.player.containerMenu.containerId, slot, button, input, mc.player);
    }

    /** Проверяет, является ли предмет "фейковым" изумрудом (Бумага + CMD 19.0) */
    private static boolean isCustomEmerald(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() != Items.PAPER) return false;
        
        // Проверяем компонент CustomModelData
        CustomModelData cmd = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (cmd != null) {
            // В дампе видно floats=[19.0]
            return cmd.floats().contains(19.0f);
        }
        return false;
    }

    /** Ищет слот с кастомным изумрудом в открытом меню */
    private static int findEmeraldSlot(Minecraft mc) {
        if (mc.player == null || mc.player.containerMenu == null) return -1;
        for (int i = 0; i < mc.player.containerMenu.slots.size(); i++) {
            ItemStack stack = mc.player.containerMenu.getSlot(i).getItem();
            if (isCustomEmerald(stack)) {
                return i;
            }
        }
        return -1;
    }

    /** Считает кастомные изумруды в инвентаре игрока */
    private static int countCustomEmeraldsInInventory(Minecraft mc) {
        int count = 0;
        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (isCustomEmerald(stack)) {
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
