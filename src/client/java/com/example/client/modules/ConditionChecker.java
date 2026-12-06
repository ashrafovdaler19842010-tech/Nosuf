package com.example.client.modules;

import com.example.client.FriendSyncManager;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.Random;

public class ConditionChecker {
    private static final Minecraft mc = Minecraft.getInstance();
    private static final Random random = new Random();

    // === НАСТРОЙКИ ===
    public static boolean enabled = false;
    public static boolean onlyCrits = true;
    public static boolean onlySword = true;
    public static boolean sprintReset = true;
    public static boolean waterAttack = true;
    public static boolean ignoreFriends = true;

    public static int minCooldown = 70;   // Нижняя граница рандома
    public static int maxCooldown = 85;   // Верхняя граница рандома

    // === ВНУТРЕННИЕ ПЕРЕМЕННЫЕ ===
    private static long lastWaterAttack = 0;
    private static int sprintResetTicks = 0;
    private static boolean shouldRestoreSprint = false;
    private static int targetCooldown = -1; // Рандомная цель кулдауна

    public static boolean isReadyToAttack() {
        if (!enabled) return false;
        if (mc.player == null || mc.level == null) return false;
        if (mc.gui.screen() != null) return false;

        // --- ЛОГИКА СБРОСА СПРИНТА (РОВНО 1 ТИК) ---
        if (sprintResetTicks > 0) {
            sprintResetTicks--;
            if (sprintResetTicks == 0) {
                if (shouldRestoreSprint) {
                    mc.options.keyUp.setDown(true);
                    shouldRestoreSprint = false;
                }
                return true; // 1 тик прошел - бьем!
            }
            return false;
        }

        // 1. Поиск цели
        Entity crosshair = mc.crosshairPickEntity;
        if (!(crosshair instanceof Player target)) return false;
        if (target == mc.player) return false;
        if (ignoreFriends && FriendSyncManager.isFriend(target.getName().getString())) return false;
        if (mc.player.distanceTo(target) > 3.0F) return false;

        // --- ЛОГИКА ДЛЯ ВОДЫ (750 мс) ---
        if (mc.player.isInWater() || mc.player.isInLava()) {
            if (!waterAttack) return false;
            if (System.currentTimeMillis() - lastWaterAttack >= 750) {
                lastWaterAttack = System.currentTimeMillis();
                return true;
            }
            return false;
        }

        // 2. Только меч
        if (onlySword && !mc.player.getMainHandItem().is(ItemTags.SWORDS)) return false;

        // 3. Только криты
        if (onlyCrits) {
            if (mc.player.onGround() || mc.player.getDeltaMovement().y >= 0) return false;
        }

        // 4. Проверка индикатора атаки (Рандомизация)
        float cooldown = mc.player.getAttackStrengthScale(0.5F) * 100f;
        
        // Если цель по кулдауну еще не выбрана - выбираем случайное число от Min до Max
        if (targetCooldown == -1) {
            targetCooldown = minCooldown + random.nextInt(Math.max(1, maxCooldown - minCooldown + 1));
        }

        // Если полоска не доросла до нашей цели И это не первый удар (100%) - ждем
        if (cooldown < targetCooldown && cooldown < 99.5f) return false;

        // Сбрасываем цель, так как сейчас будем бить
        targetCooldown = -1;

        // --- ВЫПОЛНЕНИЕ СБРОСА СПРИНТА ПЕРЕД УДАРОМ ---
        if (sprintReset && mc.player.isSprinting()) {
            mc.options.keyUp.setDown(false); // Отпускаем W
            shouldRestoreSprint = true;
            sprintResetTicks = 1; // Ждем ровно 1 тик (50мс)
            return false; // Удар произойдет в следующем тике
        }

        return true;
    }
}
