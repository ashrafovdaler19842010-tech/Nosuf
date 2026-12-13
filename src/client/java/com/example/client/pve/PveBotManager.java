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
        OPEN_CRAFT, CRAFTING_ARMOR, VERIFY_ARMOR,
        TP_504, WAIT_504, COMBINE_ARMOR,
        TP_505, WAIT_11S_505, SELL_LOOP, AH_SELL, WAIT_FOR_BUY, RELIST_AH,
        ECONOMY_503, WAIT_ECONOMY
    }

    public static State state = State.IDLE;
    public static boolean isRunning = false;
    public static long nextActionTime = 0;

    private static int retryCount = 0;
    private static int shopRetry = 0;
    private static int hotbarSlot = 0;
    
    // Переменные для крафта (верстак)
    private static int craftStage = 0;
    private static int mergeStage = 0;
    private static int mergeSmall = -1;
    private static int mergeBig = -1;
    private static int verifyStage = 0;

    // Переменные для наковальни
    private static int anvilStage = 0;
    private static int anvilSlot1 = -1;
    private static int anvilSlot2 = -1;

    // Переменные для переноса в хотбар и аукциона
    private static int hotbarTransferStage = 0;
    private static int hotbarTransferSrc = -1;
    private static int hotbarTransferDst = -1;
    private static int ahStage = 0;
    private static int economyStage = 0;

    public static void start() {
        isRunning = true;
        state = State.TP_503;
        nextActionTime = System.currentTimeMillis();
        retryCount = 0; 
        shopRetry = 0; 
        hotbarSlot = 0; 
        craftStage = 0;
        anvilStage = 0; 
        mergeStage = 0; 
        verifyStage = 0; 
        hotbarTransferStage = 0;
        ahStage = 0; 
        economyStage = 0;
        
        PveBotConfig.itemBought = false;
        PveBotConfig.itemsRelisted = false;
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
        if (mc.options != null) {
            mc.options.keyUp.setDown(false);
            mc.options.keyDown.setDown(false);
            mc.options.keyUse.setDown(false);
            mc.options.keyShift.setDown(false);
        }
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
                nextActionTime = System.currentTimeMillis() + 500;
                break;

            case WAIT_503:
                PveBotConfig.isTeleporting = false;
                PveBotConfig.antiAfkFreezeUntil = System.currentTimeMillis() + 3000;
                saveCoords(mc);
                shopRetry = 0;
                mc.player.connection.sendCommand("shop");
                state = State.OPEN_SHOP;
                nextActionTime = System.currentTimeMillis() + 500;
                break;

            case OPEN_SHOP:
                if (screen != null) {
                    clickSlot(20);
                    state = State.WAIT_MENU_1;
                    nextActionTime = System.currentTimeMillis() + 500;
                } else {
                    shopRetry++;
                    if (shopRetry < 3) {
                        mc.player.connection.sendCommand("shop");
                        nextActionTime = System.currentTimeMillis() + 500;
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
                    if (emeralds >= 96) {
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
                if (screen == null) break;

                // STAGE 0: Очистка сетки крафта
                if (craftStage == 0) {
                    mergeStage = 0;
                    mergeSmall = -1;
                    mergeBig = -1;

                    boolean found = false;
                    for (int i = 0; i <= 9; i++) {
                        if (!mc.player.containerMenu.getSlot(i).getItem().isEmpty()) {
                            clickSlot(i, 0, ContainerInput.QUICK_MOVE);
                            found = true;
                            break;
                        }
                    }
                    if (found) { 
                        nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay; 
                        break; 
                    }
                    craftStage = 1;
                }

                // STAGE 1: Распаковка изумрудных блоков (страховка)
                if (craftStage == 1) {
                    int blockSlot = findItemInInventory(mc, Items.EMERALD_BLOCK);
                    if (blockSlot != -1) {
                        clickSlot(blockSlot, 0, ContainerInput.PICKUP);
                        clickSlot(1, 1, ContainerInput.PICKUP);
                        clickSlot(0, 0, ContainerInput.QUICK_MOVE);
                        clickSlot(blockSlot, 0, ContainerInput.PICKUP);
                        nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay;
                        break;
                    }
                    craftStage = 2;
                }

                // STAGE 2: Подсчет и крафт
                if (craftStage == 2) {
                    // Мерж стаков изумрудов
                    if (mergeStage == 1) {
                        clickSlot(mergeBig, 0, ContainerInput.PICKUP);
                        mergeStage = 2;
                        nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay;
                        break;
                    }
                    if (mergeStage == 2) {
                        clickSlot(mergeSmall, 0, ContainerInput.PICKUP);
                        mergeStage = 0;
                        nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay;
                        break;
                    }

                    int[] counts = getArmorCounts(mc);
                    int missingType = -1;
                    for (int i = 0; i < 4; i++) {
                        if (counts[i] < 4) { missingType = i; break; }
                    }

                    if (missingType == -1) {
                        verifyStage = 0;
                        state = State.VERIFY_ARMOR;
                        nextActionTime = System.currentTimeMillis() + 500;
                        break;
                    }

                    int[] recipeSlots = getRecipeSlots(missingType);
                    int needed = recipeSlots.length;
                    int emeraldInvSlot = findEmeraldSlotWithAtLeast(mc, needed);

                    if (emeraldInvSlot == -1) {
                        int[] pair = findTwoEmeraldStacks(mc);
                        if (pair != null && totalEmeralds(mc) <= 64) {
                            mergeSmall = pair[0]; 
                            mergeBig = pair[1];
                            clickSlot(mergeSmall, 0, ContainerInput.PICKUP); 
                            mergeStage = 1;
                            nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay;
                            break;
                        }
                        mc.player.closeContainer(); 
                        state = State.TP_504; 
                        nextActionTime = System.currentTimeMillis() + 100; 
                        break;
                    }

                    clickSlot(emeraldInvSlot, 0, ContainerInput.PICKUP);
                    for (int slot : recipeSlots) {
                        clickSlot(slot, 1, ContainerInput.PICKUP);
                    }
                    clickSlot(emeraldInvSlot, 0, ContainerInput.PICKUP);
                    craftStage = 3; 
                    nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay;
                }

                // STAGE 3: Забрать результат
                if (craftStage == 3) {
                    clickSlot(0, 0, ContainerInput.QUICK_MOVE);
                    craftStage = 0; 
                    nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay;
                }
                break;

            case VERIFY_ARMOR:
                if (screen == null) break;
                int[] vc = getArmorCounts(mc);
                int vMissing = -1;
                for (int i = 0; i < 4; i++) if (vc[i] < 4) { vMissing = i; break; }

                if (vMissing == -1) { 
                    mc.player.closeContainer(); 
                    state = State.TP_504; 
                    nextActionTime = System.currentTimeMillis() + 100; 
                    break; 
                }
                if (totalEmeralds(mc) > 0) { 
                    craftStage = 0; 
                    state = State.CRAFTING_ARMOR; 
                    nextActionTime = System.currentTimeMillis() + 200; 
                } else { 
                    mc.player.closeContainer(); 
                    state = State.TP_504; 
                    nextActionTime = System.currentTimeMillis() + 100; 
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
                nextActionTime = System.currentTimeMillis() + 500;
                break;

            case COMBINE_ARMOR:
                if (screen != null) {
                    if (anvilStage == 0) {
                        if (!mc.player.containerMenu.getSlot(0).getItem().isEmpty()) { clickSlot(0, 0, ContainerInput.QUICK_MOVE); nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay; break; }
                        if (!mc.player.containerMenu.getSlot(1).getItem().isEmpty()) { clickSlot(1, 0, ContainerInput.QUICK_MOVE); nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay; break; }
                        if (!mc.player.containerMenu.getSlot(2).getItem().isEmpty()) { clickSlot(2, 0, ContainerInput.QUICK_MOVE); nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay; break; }
                        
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
                PveBotConfig.lastTeleportTo505 = System.currentTimeMillis();
                mc.player.connection.sendCommand("an" + PveBotConfig.sellAnarchy);
                PveBotConfig.isTeleporting = true; 
                state = State.WAIT_11S_505;
                hotbarTransferStage = 0; 
                nextActionTime = System.currentTimeMillis();
                break;

            case WAIT_11S_505:
                PveBotConfig.isTeleporting = false; 
                PveBotConfig.antiAfkFreezeUntil = System.currentTimeMillis() + 3000;
                
                if (System.currentTimeMillis() - PveBotConfig.lastTeleportTo505 >= 11000) {
                    state = State.SELL_LOOP; 
                    hotbarSlot = 0; 
                    nextActionTime = System.currentTimeMillis(); 
                    break;
                }

                doAntiAfk(mc);
                if (screen != null) { 
                    mc.player.closeContainer(); 
                    nextActionTime = System.currentTimeMillis() + 100; 
                    break; 
                }

                if (hotbarTransferStage == 0) {
                    int[] move = findItemToMoveToHotbar(mc);
                    if (move != null) { 
                        hotbarTransferSrc = move[0]; 
                        hotbarTransferDst = move[1]; 
                        clickSlot(hotbarTransferSrc, 0, ContainerInput.PICKUP); 
                        hotbarTransferStage = 1; 
                        nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay; 
                    } else {
                        nextActionTime = System.currentTimeMillis() + 100;
                    }
                } else if (hotbarTransferStage == 1) {
                    clickSlot(hotbarTransferDst, 0, ContainerInput.PICKUP); 
                    hotbarTransferStage = 0; 
                    nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay;
                }
                break;

            case SELL_LOOP:
                doAntiAfk(mc);
                if (hotbarSlot > 8) {
                    hotbarSlot = 0;
                    state = State.ECONOMY_503; // Все продано, идем вкладывать
                    economyStage = 0;
                    nextActionTime = System.currentTimeMillis();
                    break;
                }

                ItemStack stack = mc.player.getInventory().getItem(hotbarSlot);
                if (stack.isEmpty() || !isSellableArmor(stack)) {
                    hotbarSlot++; 
                    nextActionTime = System.currentTimeMillis() + PveBotConfig.actionDelay;
                } else {
                    ((InventoryAccessor) mc.player.getInventory()).setSelectedSlot(hotbarSlot);
                    mc.player.connection.sendCommand("ah sell " + PveBotConfig.sellPrice);
                    PveBotConfig.itemBought = false;
                    PveBotConfig.ahSellStartTime = System.currentTimeMillis();
                    state = State.WAIT_FOR_BUY;
                    nextActionTime = System.currentTimeMillis() + 1000;
                }
                break;

            case WAIT_FOR_BUY:
                doAntiAfk(mc);
                // Если купили — радуемся, берем следующий слот
                if (PveBotConfig.itemBought) {
                    PveBotConfig.itemBought = false;
                    hotbarSlot++;
                    state = State.SELL_LOOP;
                    nextActionTime = System.currentTimeMillis() + 500;
                    break;
                }
                
                // Если не купили за 60 секунд — перевыставляем
                if (System.currentTimeMillis() - PveBotConfig.ahSellStartTime > 60000) {
                    state = State.RELIST_AH; 
                    ahStage = 0;
                    PveBotConfig.itemsRelisted = false;
                    mc.player.connection.sendCommand("ah");
                    nextActionTime = System.currentTimeMillis() + 300; // Ждем гуи
                } else {
                    nextActionTime = System.currentTimeMillis() + 500; // просто ждем
                }
                break;

            case RELIST_AH:
                if (ahStage == 0) {
                    if (screen == null) {
                        // Если экран не открылся, пробуем еще раз
                        mc.player.connection.sendCommand("ah");
                        nextActionTime = System.currentTimeMillis() + 300;
                        break;
                    }
                    // Кликаем Хранилище (47 слот)
                    clickSlot(47);
                    ahStage = 1;
                    nextActionTime = System.currentTimeMillis() + 200;
                } else if (ahStage == 1) {
                    // Кликаем Перевыставить (53 слот)
                    clickSlot(53);
                    ahStage = 2;
                    nextActionTime = System.currentTimeMillis() + 200;
                } else if (ahStage == 2) {
                    // Закрываем экран
                    mc.player.closeContainer();
                    ahStage = 3;
                    PveBotConfig.relistingStartTime = System.currentTimeMillis();
                    nextActionTime = System.currentTimeMillis() + 200;
                } else if (ahStage == 3) {
                    // Ждем желтое сообщение "Предметы успешно перевыставлены!"
                    if (PveBotConfig.itemsRelisted || System.currentTimeMillis() - PveBotConfig.relistingStartTime > 5000) {
                        PveBotConfig.itemsRelisted = false;
                        state = State.SELL_LOOP; // Начинаем продавать заново
                        nextActionTime = System.currentTimeMillis() + 500;
                    } else {
                        nextActionTime = System.currentTimeMillis() + 200;
                    }
                }
                break;

            case ECONOMY_503:
                if (economyStage == 0) {
                    mc.player.connection.sendCommand("an" + PveBotConfig.craftAnarchy);
                    PveBotConfig.isTeleporting = true;
                    economyStage = 1;
                    nextActionTime = System.currentTimeMillis() + PveBotConfig.warpDelay;
                } else if (economyStage == 1) {
                    PveBotConfig.isTeleporting = false;
                    PveBotConfig.antiAfkFreezeUntil = System.currentTimeMillis() + 3000;
                    saveCoords(mc);
                    mc.player.connection.sendCommand("clan invest 1200000");
                    economyStage = 2;
                    nextActionTime = System.currentTimeMillis() + 1000;
                } else if (economyStage == 2) {
                    mc.player.connection.sendCommand("clan withdraw 480000");
                    economyStage = 3;
                    nextActionTime = System.currentTimeMillis() + 1000;
                } else if (economyStage == 3) {
                    state = State.WAIT_503;
                    nextActionTime = System.currentTimeMillis();
                }
                break;
        }
    }

    // ==== ВСПОМОГАТЕЛЬНЫЕ МЕТОДЫ (ПОЛНЫЕ) ====

    private static boolean isDiamondArmor(ItemStack stack) {
        return stack.is(Items.DIAMOND_HELMET) || stack.is(Items.DIAMOND_CHESTPLATE)
            || stack.is(Items.DIAMOND_LEGGINGS) || stack.is(Items.DIAMOND_BOOTS);
    }

    private static int[] getArmorCounts(Minecraft mc) {
        int[] counts = new int[4];
        for (int i = 0; i < mc.player.getInventory().getContainerSize(); i++) {
            ItemStack stack = mc.player.getInventory().getItem(i);
            if (stack.isEmpty() || !isDiamondArmor(stack)) continue;
            Equippable equip = stack.get(DataComponents.EQUIPPABLE);
            if (equip == null) continue;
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
            case 1: return new int[]{1, 3, 4, 5, 6, 7, 8, 9}; 
            case 2: return new int[]{1, 2, 3, 4, 6, 7, 9};
            case 3: return new int[]{4, 6, 7, 9};
            default: return new int[]{};
        }
    }

    private static int findEmeraldSlotWithAtLeast(Minecraft mc, int minCount) {
        for (int i = 10; i < mc.player.containerMenu.slots.size(); i++) {
            ItemStack s = mc.player.containerMenu.getSlot(i).getItem();
            if (s.is(Items.EMERALD) && s.getCount() >= minCount) return i;
        }
        return -1;
    }

    private static int[] findTwoEmeraldStacks(Minecraft mc) {
        int first = -1;
        for (int i = 10; i < mc.player.containerMenu.slots.size(); i++) {
            ItemStack s = mc.player.containerMenu.getSlot(i).getItem();
            if (!s.is(Items.EMERALD)) continue;
            if (first == -1) first = i;
            else return new int[]{first, i};
        }
        return null;
    }

    private static int totalEmeralds(Minecraft mc) {
        int total = 0;
        for (int i = 9; i <= 44; i++) {
            ItemStack s = mc.player.inventoryMenu.getSlot(i).getItem();
            if (s.is(Items.EMERALD)) total += s.getCount();
        }
        return total;
    }

    private static int[] findItemToMoveToHotbar(Minecraft mc) {
        for (int i = 9; i <= 35; i++) {
            ItemStack s = mc.player.inventoryMenu.getSlot(i).getItem();
            if (s.isEmpty() || !isSellableArmor(s)) continue;
            for (int j = 36; j <= 44; j++) {
                if (mc.player.inventoryMenu.getSlot(j).getItem().isEmpty()) return new int[]{i, j};
            }
        }
        return null;
    }

    private static int[] findAnvilPair(Minecraft mc) {
        for (int i = 3; i < mc.player.containerMenu.slots.size(); i++) {
            ItemStack stack1 = mc.player.containerMenu.getSlot(i).getItem();
            if (stack1.isEmpty() || !isDiamondArmor(stack1)) continue;
            int prot1 = getProtectionLevel(stack1);
            if (prot1 == -1 || prot1 >= 5) continue;
            for (int j = i + 1; j < mc.player.containerMenu.slots.size(); j++) {
                ItemStack stack2 = mc.player.containerMenu.getSlot(j).getItem();
                if (stack2.isEmpty() || !stack2.is(stack1.getItem())) continue;
                if (getProtectionLevel(stack2) == prot1) return new int[]{i, j};
            }
        }
        return null;
    }

    private static int getProtectionLevel(ItemStack stack) {
        var enchants = stack.get(DataComponents.ENCHANTMENTS);
        if (enchants != null) {
            for (var entry : enchants.entrySet()) {
                if (entry.getKey().is(Enchantments.PROTECTION)) return entry.getIntValue();
            }
        }
        return -1;
    }

    private static boolean isSellableArmor(ItemStack stack) {
        if (stack.isEmpty() || !isDiamondArmor(stack)) return false;
        return getProtectionLevel(stack) == 5;
    }

    private static void clickSlot(int slot) { clickSlot(slot, 0, ContainerInput.PICKUP); }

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
            if (stack.getItem() == Items.EMERALD || isCustomEmerald(stack)) count += stack.getCount();
        }
        return count;
    }

    private static void saveCoords(Minecraft mc) {
        PveBotConfig.lastX = mc.player.getX(); PveBotConfig.lastY = mc.player.getY(); PveBotConfig.lastZ = mc.player.getZ();
    }

    private static boolean checkModeratorTeleport(Minecraft mc) {
        if (PveBotConfig.isTeleporting) { saveCoords(mc); return false; }
        double distSq = Math.pow(mc.player.getX() - PveBotConfig.lastX, 2) + Math.pow(mc.player.getY() - PveBotConfig.lastY, 2) + Math.pow(mc.player.getZ() - PveBotConfig.lastZ, 2);
        if (distSq > 2500 && System.currentTimeMillis() > PveBotConfig.hubTimer) {
            mc.player.connection.sendCommand("hub"); PveBotConfig.hubTimer = System.currentTimeMillis() + 15 * 60 * 1000; stop();
            mc.player.sendSystemMessage(Component.literal("§c[PVE] Телепорт модером! В хабе на 15 минут.")); return true;
        }
        if (distSq < 25) saveCoords(mc);
        return false;
    }

    private static void doAntiAfk(Minecraft mc) {
        if (System.currentTimeMillis() < PveBotConfig.antiAfkFreezeUntil || mc.player == null) return;
        long now = System.currentTimeMillis();
        if (now - PveBotConfig.lastAntiAfkAction > 2000) {
            PveBotConfig.isAntiAfkMoving = true;
            mc.player.setYRot(mc.player.getYRot() + (float) (Math.random() * 6 - 3));
            mc.player.setXRot(mc.player.getXRot() + (float) (Math.random() * 2 - 1));
            if (Math.abs(mc.player.getXRot()) > 20f) mc.player.setXRot(mc.player.getXRot() * 0.9f);
            
            boolean forward = Math.random() > 0.5;
            if (forward) mc.options.keyUp.setDown(true); else mc.options.keyDown.setDown(true);

            new Thread(() -> {
                try { Thread.sleep(50); } catch (InterruptedException ignored) {}
                mc.options.keyUp.setDown(false); mc.options.keyDown.setDown(false); PveBotConfig.isAntiAfkMoving = false;
            }).start();
            PveBotConfig.lastAntiAfkAction = now;
        }
    }
}
