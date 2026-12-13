package com.example.client.pve;

import com.example.client.config.PveBotConfig;
import com.example.client.mixin.InventoryAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.equipment.Equippable;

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
    private static int craftStage = 0; 

    // Переменные для наковальни
    private static int anvilStage = 0;
    private static int anvilSlot1 = -1;
    private static int anvilSlot2 = -1;

    public static void start() {
        isRunning = true;
        state = State.TP_503;
        nextActionTime = System.currentTimeMillis();
        retryCount = 0;
        shopRetry = 0;
        hotbarSlot = 0;
        craftStage = 0;
        anvilStage = 0;
        PveBotConfig.isTeleporting = true;
        PveBotConfig.antiAfkFreezeUntil = System.currentTimeMillis() + 3000; 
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
                PveBotConfig.antiAfkFreezeUntil = System.currentTimeMillis() + 3000; 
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
                    if (shopRetry > 30) { 
                        mc.player.closeContainer();
                        state = State.OPEN_CRAFT;
                        nextActionTime = System.currentTimeMillis() + 100;
                    } else nextActionTime = System.currentTimeMillis() + 100;
                }
                break;

            case BUY_EMERALDS:
                if (screen != null) {
                    int emeralds = countEmeraldsInInventory(mc);
                    if (emeralds >= 96) { // 1.5 стака
                        mc.player.closeContainer();
                        state = State.OPEN_CRAFT;
                        nextActionTime = System.currentTimeMillis() + 100;
                    } else {
                        int slot = findEmeraldSlot(mc);
                        if (slot != -1) {
                            clickSlot(slot, 0, ContainerInput.QUICK_MOVE);
                            nextActionTime = System.currentTimeMillis() + PveBotConfig.clickDelay; 
                        } else {
                            nextActionTime = System.currentTimeMillis() + 100;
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
                    // 1. ОЧИСТКА СЕТКИ (если что-то застряло)
                    if (craftStage == 0) {
                        boolean found = false;
                        for (int i = 0; i <= 9; i++) {
                            if (!mc.player.containerMenu.getSlot(i).getItem().isEmpty()) {
                                clickSlot(i, 0, ContainerInput.QUICK_MOVE);
                                found = true;
                                break;
                            }
                        }
                        if (found) { nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay; break; }
                        else { craftStage = 1; }
                    }

                    // 2. РАСПАКОВКА БЛОКОВ (Если есть блоки, разбиваем на изумруды)
                    if (craftStage == 1) {
                        int blockSlot = findItemInInventory(mc, Items.EMERALD_BLOCK);
                        if (blockSlot != -1) {
                            clickSlot(blockSlot, 0, ContainerInput.PICKUP); // Берем блок
                            clickSlot(1, 1, ContainerInput.PICKUP); // Кладем 1 блок в левый верхний слот
                            clickSlot(0, 0, ContainerInput.QUICK_MOVE); // Забираем 9 изумрудов
                            clickSlot(blockSlot, 0, ContainerInput.PICKUP); // Возвращаем остаток блоков
                            nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay;
                            break;
                        } else {
                            craftStage = 2; // Блоков нет, переходим к подсчету
                        }
                    }

                    // 3. ПРОВЕРКА: ЕСТЬ ЛИ ПО 4 ШТУКИ КАЖДОЙ БРОНИ?
                    if (craftStage == 2) {
                        int[] counts = getArmorCounts(mc);
                        int missingType = -1;
                        for (int i = 0; i < 4; i++) {
                            if (counts[i] < 4) { missingType = i; break; }
                        }

                        if (missingType == -1) {
                            // Все скрафчено (4 шлема, 4 нагрудника, 4 поножи, 4 ботинки)!
                            mc.player.closeContainer();
                            state = State.TP_504;
                            nextActionTime = System.currentTimeMillis() + 100;
                            break;
                        }

                        // Ищем материал для крафта
                        int emeraldInvSlot = findItemInInventory(mc, Items.EMERALD);
                        if (emeraldInvSlot == -1) emeraldInvSlot = findEmeraldSlot(mc);

                        if (emeraldInvSlot == -1) {
                            // Материалов больше нет, идем дальше
                            mc.player.closeContainer();
                            state = State.TP_504;
                            nextActionTime = System.currentTimeMillis() + 100;
                            break;
                        }

                        // 4. КРАФТ НЕДОСТАЮЩЕГО ЭЛЕМЕНТА
                        int[] recipeSlots = getRecipeSlots(missingType);
                        clickSlot(emeraldInvSlot, 0, ContainerInput.PICKUP);
                        for (int slot : recipeSlots) {
                            clickSlot(slot, 1, ContainerInput.PICKUP); 
                        }
                        clickSlot(emeraldInvSlot, 0, ContainerInput.PICKUP);
                        
                        craftStage = 3;
                        nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay; 
                    }

                    // 5. ЗАБРАТЬ РЕЗУЛЬТАТ
                    if (craftStage == 3) {
                        clickSlot(0, 0, ContainerInput.QUICK_MOVE);
                        craftStage = 0; // Возвращаемся в начало (очистка, распаковка, проверка)
                        nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay;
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
                PveBotConfig.antiAfkFreezeUntil = System.currentTimeMillis() + 3000; 
                saveCoords(mc);
                mc.options.keyUse.setDown(true); 
                state = State.COMBINE_ARMOR;
                nextActionTime = System.currentTimeMillis() + 1000; 
                break;

            case COMBINE_ARMOR:
                if (screen != null) {
                    if (anvilStage == 0) {
                        // Очистка наковальни
                        if (!mc.player.containerMenu.getSlot(0).getItem().isEmpty()) { clickSlot(0, 0, ContainerInput.QUICK_MOVE); nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay; break; }
                        if (!mc.player.containerMenu.getSlot(1).getItem().isEmpty()) { clickSlot(1, 0, ContainerInput.QUICK_MOVE); nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay; break; }
                        if (!mc.player.containerMenu.getSlot(2).getItem().isEmpty()) { clickSlot(2, 0, ContainerInput.QUICK_MOVE); nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay; break; }

                        // Поиск пары
                        int[] pair = findAnvilPair(mc);
                        if (pair == null) {
                            mc.player.closeContainer();
                            state = State.TP_505;
                            nextActionTime = System.currentTimeMillis() + 100;
                        } else {
                            anvilSlot1 = pair[0];
                            anvilSlot2 = pair[1];
                            anvilStage = 1;
                            nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay;
                        }
                    } else if (anvilStage == 1) {
                        clickSlot(anvilSlot1, 0, ContainerInput.PICKUP); 
                        clickSlot(0, 0, ContainerInput.PICKUP); 
                        anvilStage = 2;
                        nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay;
                    } else if (anvilStage == 2) {
                        clickSlot(anvilSlot2, 0, ContainerInput.PICKUP); 
                        clickSlot(1, 0, ContainerInput.PICKUP); 
                        anvilStage = 3;
                        nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay;
                    } else if (anvilStage == 3) {
                        clickSlot(2, 0, ContainerInput.QUICK_MOVE); 
                        anvilStage = 0;
                        nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay;
                    }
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
                PveBotConfig.antiAfkFreezeUntil = System.currentTimeMillis() + 3000; 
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
                
                if (stack.isEmpty() || !isSellableArmor(stack)) {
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
                if (hand.isEmpty() || !isSellableArmor(hand)) {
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
                    nextActionTime = System.currentTimeMillis() + PveBotConfig.clickDelay;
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

    // Подсчет количества каждого элемента брони в инвентаре
    private static int[] getArmorCounts(Minecraft mc) {
        int[] counts = new int[4]; // 0: Шлем, 1: Нагрудник, 2: Поножи, 3: Ботинки
        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (stack.isEmpty() || !stack.has(DataComponents.EQUIPPABLE)) continue;
            
            Equippable equip = stack.get(DataComponents.EQUIPPABLE);
            if (equip.slot() == EquipmentSlot.HEAD) counts[0]++;
            else if (equip.slot() == EquipmentSlot.CHEST) counts[1]++;
            else if (equip.slot() == EquipmentSlot.LEGS) counts[2]++;
            else if (equip.slot() == EquipmentSlot.FEET) counts[3]++;
        }
        return counts;
    }

    private static int[] getRecipeSlots(int armorType) {
        switch (armorType) {
            case 0: return new int[]{1, 2, 3, 4, 6}; 
            case 1: return new int[]{1, 2, 3, 4, 5, 6, 7, 8, 9}; 
            case 2: return new int[]{1, 2, 3, 4, 6, 7, 9}; 
            case 3: return new int[]{4, 6, 7, 9}; 
            default: return new int[]{};
        }
    }

    // Поиск двух одинаковых броней с одинаковым уровнем защиты
    private static int[] findAnvilPair(Minecraft mc) {
        for (int i = 3; i < mc.player.containerMenu.slots.size(); i++) { 
            ItemStack stack1 = mc.player.containerMenu.getSlot(i).getItem();
            if (stack1.isEmpty() || !isArmor(stack1)) continue;
            
            int prot1 = getProtectionLevel(stack1);
            if (prot1 == -1 || prot1 >= 5) continue; 

            for (int j = i + 1; j < mc.player.containerMenu.slots.size(); j++) {
                ItemStack stack2 = mc.player.containerMenu.getSlot(j).getItem();
                if (stack2.isEmpty() || !stack2.is(stack1.getItem())) continue;
                
                int prot2 = getProtectionLevel(stack2);
                if (prot2 == prot1) {
                    return new int[]{i, j}; 
                }
            }
        }
        return null;
    }

    private static boolean isArmor(ItemStack stack) {
        return stack.has(DataComponents.EQUIPPABLE);
    }

    private static int getProtectionLevel(ItemStack stack) {
        var enchants = stack.get(DataComponents.ENCHANTMENTS);
        if (enchants != null) {
            for (var entry : enchants.entrySet()) {
                if (entry.getKey().is(Enchantments.PROTECTION)) {
                    return entry.getIntValue();
                }
            }
        }
        return -1;
    }

    private static boolean isSellableArmor(ItemStack stack) {
        if (stack.isEmpty() || !isArmor(stack)) return false;
        return getProtectionLevel(stack) == 5;
    }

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

    private static int findItemInInventory(Minecraft mc, net.minecraft.world.item.Item item) {
        for (int i = 10; i < mc.player.containerMenu.slots.size(); i++) {
            ItemStack stack = mc.player.containerMenu.getSlot(i).getItem();
            if (stack.is(item)) return i;
        }
        return -1;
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

    private static int countEmeraldsInInventory(Minecraft mc) {
        int count = 0;
        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (stack.isEmpty()) continue;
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
        if (System.currentTimeMillis() < PveBotConfig.antiAfkFreezeUntil) return;
        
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
