package com.example.client.modules;

import com.example.client.FriendSyncManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.SwingAnimation;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.EntityHitResult;

public class TriggerBot {
    private static final Minecraft mc = Minecraft.getInstance();

    // === НАСТРОЙКИ (Для GUI) ===
    public static boolean enabled = false;
    public static boolean onlyCrits = true; // Оставлено для совместимости с GUI
    public static boolean attackWhileEating = false;
    public static boolean throughShield = true;
    public static boolean ignoreFriends = true;
    public static boolean targetPlayers = true;
    public static boolean targetMobs = true;
    public static boolean targetMonsters = true;
    public static boolean targetVillagers = true;

    // === ВНУТРЕННИЕ ПЕРЕМЕННЫЕ (логика пика прыжка из 1.21.4) ===
    private static boolean attackedThisJump = false;
    private static double lastVelocityY = 0;
    private static boolean peakReached = false;
    private static int postPeakTicks = 0;
    private static final int ATTACK_DELAY_TICKS = 2;
    private static final double REACH = 3.0;

    public static void update() {
        if (!enabled) return;
        if (mc.player == null || mc.level == null || mc.interactionManager == null) return;
        if (mc.gui.screen() != null) return;

        // Сброс состояния при приземлении
        if (mc.player.onGround()) {
            attackedThisJump = false;
            lastVelocityY = 0;
            peakReached = false;
            postPeakTicks = 0;
        }

        // 1. Поиск цели
        LivingEntity target = null;
        if (mc.crosshairPickEntity instanceof EntityHitResult ehr) {
            Entity e = ehr.getEntity();
            if (e instanceof LivingEntity living && isValidTarget(living)) {
                target = living;
            }
        }
        if (target == null) return;

        // 2. Проверка "Бить когда ешь"
        if (!attackWhileEating && mc.player.isUsingItem() && !mc.player.getUseItem().is(Items.SHIELD)) {
            return;
        }

        // 3. Проверка кулдауна атаки
        if (mc.player.getAttackStrengthScale(0.5F) < 0.9F) return;

        // 4. Бить сквозь щит
        if (throughShield && mc.player.isUsingItem() && mc.player.getUseItem().is(Items.SHIELD)) {
            mc.interactionManager.stopUsingItem(mc.player);
        }

        // 5. Только криты (логика из твоего кода для 1.21.4)
        if (onlyCrits) {
            boolean canCrit = !mc.player.onGround() &&
                              !mc.player.isInWater() &&
                              !mc.player.onClimbable();
            if (!canCrit) {
                lastVelocityY = 0;
                peakReached = false;
                postPeakTicks = 0;
                return;
            }
        }

        if (attackedThisJump) return;

        // 6. Проверка дистанции
        if (mc.player.distanceToSqr(target) > REACH * REACH) return;

        // 7. Логика пика прыжка (из 1.21.4)
        double currentVelY = mc.player.getDeltaMovement().y;
        boolean isPeak = lastVelocityY > 0 && currentVelY <= 0;

        if (isPeak) {
            peakReached = true;
            postPeakTicks = 0;
        }

        if (peakReached) {
            postPeakTicks++;
        }

        lastVelocityY = currentVelY;

        if (!peakReached || postPeakTicks < ATTACK_DELAY_TICKS) return;

        // === ИСПРАВЛЕННЫЙ ПОРЯДОК ПАКЕТОВ ДЛЯ 26.3 ===
        // 1. ATTACK (INTERACT)
        mc.interactionManager.attack(mc.player, target);

        // 2. ANIMATION (взмах) — ПРАВИЛЬНЫЙ ВЫЗОВ ДЛЯ 26.3
        //    Используем SwingAnimation.WHACK (обычный удар).
        mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.WHACK);

        attackedThisJump = true;
        peakReached = false;
        postPeakTicks = 0;
    }

    private static boolean isValidTarget(LivingEntity entity) {
        if (entity == null || entity.isDeadOrDying() || !entity.isAlive() || entity == mc.player) return false;
        if (entity instanceof ArmorStand) return false;

        // Проверка AntiBot (если у тебя есть такой менеджер — раскомментируй и адаптируй)
        // if (Manager.FUNCTION_MANAGER.antiBot.check(entity)) return false;

        if (entity instanceof Player) {
            if (!targetPlayers) return false;
            if (ignoreFriends && FriendSyncManager.isFriend(entity.getName().getString())) return false;
        } else if (entity instanceof Villager && !targetVillagers) {
            return false;
        } else if (entity instanceof Monster && !targetMonsters) {
            return false;
        } else if (entity instanceof Animal && !targetMobs) {
            return false;
        }

        return !entity.hasEffect(MobEffects.INVISIBILITY) || mc.player.canSee(entity);
    }
}
