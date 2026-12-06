package com.example.client.modules;

import com.example.client.FriendSyncManager;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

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

    public static int minCooldown = 70;
    public static int maxCooldown = 85;

    // === ВНУТРЕННИЕ ПЕРЕМЕННЫЕ ===
    private static long lastWaterAttack = 0;
    private static int sprintResetTicks = 0;
    private static boolean shouldRestoreSprint = false;
    private static int targetCooldown = -1;

    public static boolean isReadyToAttack() {
        if (!enabled) return false;
        if (mc.player == null || mc.level == null) return false;
        if (mc.gui.screen() != null) return false;

        // --- ЛОГИКА СБРОСА СПРИНТА ---
        if (sprintResetTicks > 0) {
            sprintResetTicks--;
            if (sprintResetTicks == 0) {
                if (shouldRestoreSprint) {
                    mc.options.keyUp.setDown(true);
                    shouldRestoreSprint = false;
                }
                return true;
            }
            return false;
        }

        // 1. Честный поиск цели лучом (RayTrace), чтобы не бить по воздуху
        HitResult hitResult = mc.player.pick(3.0D, 0.0F, false);
        if (!(hitResult instanceof EntityHitResult entityHit)) return false;
        
        Entity crosshair = entityHit.getEntity();
        if (!(crosshair instanceof Player target)) return false;
        if (target == mc.player) return false;
        if (ignoreFriends && FriendSyncManager.isFriend(target.getName().getString())) return false;
        
        // Строгое ограничение дистанции
        if (mc.player.distanceTo(target) > 2.999F) return false;

        // Проверка, что цель действительно видна (не за блоком)
        if (!mc.player.hasLineOfSight(target)) return false;

        // --- ЛОГИКА ДЛЯ ВОДЫ ---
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

        // 3. Проверка на получение урона (Фикс отсутствия крита)
        // Если игрок недавно получил урон, крит не работает. Ждем окончания анимации.
        if (mc.player.hurtTime > 0) return false;

        // 4. Только криты
        if (onlyCrits) {
            if (mc.player.onGround() || mc.player.getDeltaMovement().y >= 0) return false;
        }

        // 5. Проверка индикатора атаки (Рандомизация)
        float cooldown = mc.player.getAttackStrengthScale(0.5F) * 100f;
        
        if (targetCooldown == -1) {
            targetCooldown = minCooldown + random.nextInt(Math.max(1, maxCooldown - minCooldown + 1));
        }

        if (cooldown < targetCooldown && cooldown < 99.5f) return false;

        targetCooldown = -1;

        // --- ВЫПОЛНЕНИЕ СБРОСА СПРИНТА ---
        if (sprintReset && mc.player.isSprinting()) {
            mc.options.keyUp.setDown(false);
            shouldRestoreSprint = true;
            sprintResetTicks = 1;
            return false;
        }

        return true;
    }
}
