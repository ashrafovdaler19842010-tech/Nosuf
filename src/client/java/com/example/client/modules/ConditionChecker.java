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

    public static boolean enabled = false;
    public static boolean onlyCrits = true;
    public static boolean onlySword = true;
    public static boolean sprintReset = true;
    public static boolean waterAttack = true;
    public static boolean ignoreFriends = true;

    public static int minCooldown = 70;
    public static int maxCooldown = 85;

    private static long lastWaterAttack = 0;
    private static int sprintResetTicks = 0;
    private static boolean shouldRestoreSprint = false;
    private static int targetCooldown = -1;

    public static boolean isReadyToAttack() {
        if (!enabled) return false;
        if (mc.player == null || mc.level == null) return false;
        if (mc.gui.screen() != null) return false;

        // Сброс спринта (1 тик)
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

        // Честный поиск цели
        Entity crosshair = mc.crosshairPickEntity;
        if (!(crosshair instanceof Player target)) return false;
        if (target == mc.player) return false;
        if (ignoreFriends && FriendSyncManager.isFriend(target.getName().getString())) return false;
        if (mc.player.distanceTo(target) > 2.999F) return false;
        if (!mc.player.hasLineOfSight(target)) return false;

        // Вода
        if (mc.player.isInWater() || mc.player.isInLava()) {
            if (!waterAttack) return false;
            if (System.currentTimeMillis() - lastWaterAttack >= 750) {
                lastWaterAttack = System.currentTimeMillis();
                return true;
            }
            return false;
        }

        if (onlySword && !mc.player.getMainHandItem().is(ItemTags.SWORDS)) return false;

        // === УБРАНА ПРОВЕРКА hurtTime ===
        // Теперь бот не блокируется на секунду после урона.

        if (onlyCrits) {
            // Бьём только если падаем (y < 0) и не на земле.
            // Если игрока подкинуло от урона (y >= 0), бот просто подождёт, пока он начнёт падать.
            if (mc.player.onGround() || mc.player.getDeltaMovement().y >= 0) return false;
        }

        float cooldown = mc.player.getAttackStrengthScale(0.5F) * 100f;
        
        if (targetCooldown == -1) {
            targetCooldown = minCooldown + random.nextInt(Math.max(1, maxCooldown - minCooldown + 1));
        }

        if (cooldown < targetCooldown && cooldown < 99.5f) return false;

        targetCooldown = -1;

        if (sprintReset && mc.player.isSprinting()) {
            mc.options.keyUp.setDown(false);
            shouldRestoreSprint = true;
            sprintResetTicks = 1;
            return false;
        }

        return true;
    }
}
