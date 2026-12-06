package com.example.client.modules;

import com.example.client.FriendSyncManager;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class ConditionChecker {
    private static final Minecraft mc = Minecraft.getInstance();

    // === НАСТРОЙКИ ===
    public static boolean enabled = false;
    public static boolean onlyCrits = true;
    public static boolean onlySword = true;
    public static boolean sprintReset = true;
    public static boolean waterAttack = true;
    public static boolean ignoreFriends = true;

    public static int minCooldown = 78;
    public static int maxCooldown = 85;

    // === ВНУТРЕННИЕ ПЕРЕМЕННЫЕ ===
    private static long lastWaterAttack = 0;
    private static int sprintResetTicks = 0;
    private static boolean shouldRestoreSprint = false;

    public static boolean isReadyToAttack() {
        if (!enabled) return false;
        if (mc.player == null || mc.level == null) return false;
        if (mc.gui.screen() != null) return false;

        // --- ЛОГИКА СБРОСА СПРИНТА ---
        if (sprintResetTicks > 0) {
            sprintResetTicks--;
            if (sprintResetTicks == 0) {
                // Возвращаем W на место, если мы его сами отпустили
                if (shouldRestoreSprint) {
                    mc.options.keyUp.setDown(true);
                    shouldRestoreSprint = false;
                }
                return true; // Время пришло - бьем!
            }
            return false; // Ждем тики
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

        // 3. Только криты (падаем)
        if (onlyCrits) {
            if (mc.player.onGround() || mc.player.getDeltaMovement().y >= 0) return false;
        }

        // 4. Проверка индикатора атаки (Кулдаун)
        float cooldown = mc.player.getAttackStrengthScale(0.5F) * 100f;
        if (cooldown < minCooldown || cooldown > maxCooldown) return false;

        // --- ВЫПОЛНЕНИЕ СБРОСА СПРИНТА ПЕРЕД УДАРОМ ---
        if (sprintReset && mc.player.isSprinting()) {
            mc.options.keyUp.setDown(false); // Отпускаем W
            shouldRestoreSprint = true;
            sprintResetTicks = 2; // Ждем 2 тика (100 мс)
            return false; // Удар произойдет в следующем тике, когда sprintResetTicks дойдет до 0
        }

        return true;
    }
}
