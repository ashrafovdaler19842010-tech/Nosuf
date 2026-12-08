package com.example.client.modules;

import com.example.client.config.AuraConfig;
import com.example.client.util.CombatUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class KillAuraBrain {
    
    // Флаг для кликера: если true, кликер в этом же тике нажмёт ЛКМ
    public static boolean shouldClick = false;

    // Состояния
    private static boolean critUsedThisJump = false;
    private static boolean wasMovingUp = false;
    private static boolean isKnockedBack = false; // Защита от подлёта от урона
    private static long lastGroundAttackTime = 0;
    private static long landedTime = 0;

    public static void tick() {
        shouldClick = false; // Сбрасываем флаг каждый тик

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !AuraConfig.enabled) {
            reset();
            return;
        }

        // 1. Проверка: только меч
        if (!CombatUtil.isHoldingSword()) {
            reset();
            return;
        }

        // 2. Обновляем цель (если цель умерла или выключили ауру, она сбросится)
        TargetManager.updateTarget();
        LivingEntity target = TargetManager.getCurrentTarget();

        if (target == null || !CombatUtil.isValidTarget(target) || !CombatUtil.isTargetInRange(target)) {
            reset();
            return;
        }

        // 3. Проверка: наведён ли я на цель (угол обзора)
        if (!isLookingAt(target)) {
            return; // Ждём, пока ротация доведёт прицел
        }

        // --- ОБНОВЛЕНИЕ ФАЗ ДВИЖЕНИЯ ---
        boolean movingUp = CombatUtil.isMovingUp();
        boolean falling = CombatUtil.isFalling();
        boolean onGround = mc.player.onGround();

        // Если мы на земле, сбрасываем флаг крита для следующего прыжка
        if (onGround) {
            if (wasMovingUp || falling) {
                landedTime = System.currentTimeMillis(); // Засекаем время приземления
            }
            critUsedThisJump = false;
        }

        // Защита от подлёта от урона (противник ударил первым, нас подбросило)
        if (CombatUtil.isRecentlyHurt() && movingUp) {
            isKnockedBack = true;
        }
        
        // Если мы начали падать (даже от урона), снимаем блокировку
        if (falling || !movingUp) {
            isKnockedBack = false;
        }

        // --- ЛОГИКА АТАКИ ---
        long currentTime = System.currentTimeMillis();

        if (movingUp) {
            // Если летим вверх (прыжок или подлёт от урона) — НЕ БЬЁМ
            wasMovingUp = true;
            return;
        }

        if (falling && !isKnockedBack) {
            // ФАЗА КРИТА
            // Проверяем окно 89-93% и то, что мы еще не били в этом прыжке
            if (!critUsedThisJump && CombatUtil.isCritIndicatorReady()) {
                shouldClick = true;
                critUsedThisJump = true; // Блокируем повторный крит до приземления
            }
        } else if (onGround && (currentTime - landedTime > 500)) {
            // ФАЗА ЗЕМЛИ
            // Прошло более 0.5 сек с момента приземления, и мы не прыгнули
            
            // Проверяем задержку 750мс
            if (currentTime - lastGroundAttackTime >= AuraConfig.groundAttackDelayMs) {
                // Проверяем окно 95-100%
                if (CombatUtil.isGroundIndicatorReady()) {
                    shouldClick = true;
                    lastGroundAttackTime = currentTime; // Обновляем таймер
                }
            }
        }

        wasMovingUp = movingUp;
    }

    // Проверка, смотрим ли мы на хитбокс цели
    private static boolean isLookingAt(LivingEntity target) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;

        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        Vec3 targetPos = TargetManager.getClosestHitboxPoint(target, eyePos);
        Vec3 lookVec = mc.player.getViewVector(1.0f);
        
        // Вектор от глаз до цели
        Vec3 toTarget = targetPos.subtract(eyePos).normalize();
        
        // Скалярное произведение (1.0 = смотрим прямо, 0.0 = смотрим в сторону)
        double dot = lookVec.dot(toTarget);
        
        // Если косинус угла больше 0.95 (угол меньше ~18 градусов), считаем что наведены
        return dot > 0.95;
    }

    private static void reset() {
        shouldClick = false;
        critUsedThisJump = false;
        wasMovingUp = false;
        isKnockedBack = false;
    }
}
