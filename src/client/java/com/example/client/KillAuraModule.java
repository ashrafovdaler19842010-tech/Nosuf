package com.example.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.tags.ItemTags;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.stream.Collectors;

public class KillAuraModule {
    public static boolean enabled = false;

    // === 1) Range Attack & 2) Range (Aim) ===
    public static int rangeAttack = 3;        // 1-6 блоков (дальность атаки)
    public static float aimRange = 3.0f;      // 3.0-6.0 (дальность наводки)

    // === 3) Условия ===
    public static boolean onlySword = false;
    public static boolean onlyCriticals = false;
    public static boolean noContainer = false;
    public static boolean noFriend = true;

    // === 4) Fall Mode (задержка после прыжка) ===
    public static float fallDelay = 0.0f;     // 0.0 - 1.0 (в тиках, 20 тиков = 1 сек)

    // === 5) Attack Mode (рандомизация скорости атаки) ===
    public static float attackRandom = 0.0f;  // 0.0 - 5.0 (множитель задержки)

    // === 6) Fall One Hit ===
    public static boolean fallOneHit = false;

    // === 7) Сброс спринта перед ударом ===
    public static boolean sprintReset = false;
    public static int sprintResetRandom = 1; // 1-15 мс

    // === 8) Free Look (уже реализован миксинами, но управление здесь) ===
    public static boolean freeLookEnabled = false;
    public static float freeLookYaw = 0.0f;
    public static float freeLookPitch = 0.0f;

    // === 9) Random Aim Point (прицеливание в случайную точку) ===
    private static final Random random = new Random();

    // === 10) Target (фокус на одной цели) ===
    private static Player target = null;

    // === Внутренние переменные для таймингов ===
    private static int attackCooldown = 0;
    private static boolean hasHitThisFall = false;
    private static boolean wasSprintKeyDown = false;
    private static boolean wasForwardKeyDown = false;

    public static void tick() {
        if (!enabled) {
            target = null;
            freeLookEnabled = false;
            return;
        }

        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null) return;
        if (client.player.isDeadOrDying() || client.player.isSpectator()) return;

        // === 3) Проверка контейнера ===
        if (noContainer && client.gui.screen() != null) return;

        // === 10) Выбор цели (только ближайший игрок) ===
        if (target == null || target.isDeadOrDying() || client.player.distanceTo(target) > rangeAttack + 2.0f) {
            target = findNearestTarget(client);
        }
        if (target == null) {
            freeLookEnabled = false;
            return;
        }

        // === 3) Проверка условий (меч, криты, друг) ===
        if (onlySword && !client.player.getMainHandItem().is(ItemTags.SWORDS)) return;
        if (noFriend && FriendSyncManager.isFriend(target.getName().getString())) {
            target = null;
            return;
        }

        // === 9) Random Aim Point ===
        Vec3 aimPoint = getRandomAimPoint(target);

        // === 9) Ротация под FunTime (GCD Fix + плавность) ===
        float[] rotations = calculateFunTimeRotations(client, aimPoint);

        // === 8) Free Look (камера независима, но тело поворачиваем для атаки) ===
        // Углы тела меняем только в момент атаки (перед ударом)
        // Камера уже отвязана миксинами.

        // === 4) Fall Mode ===
        if (fallDelay > 0.0f && !client.player.onGround()) {
            // Если мы в падении, но ещё не прошло нужное время — не бьём
            // (упрощённо: просто ждём, пока fallDistance не станет достаточным)
            if (client.player.fallDistance < fallDelay * 3.0f) return;
        }

        // === 6) Fall One Hit ===
        if (fallOneHit && !client.player.onGround()) {
            if (hasHitThisFall) return;
        } else if (fallOneHit && client.player.onGround()) {
            hasHitThisFall = false;
        }

        // === 5) Attack Mode (рандомизация) ===
        if (attackRandom > 0.0f) {
            if (attackCooldown > 0) {
                attackCooldown--;
                return;
            }
            // Случайная задержка от 0 до attackRandom * 10 тиков
            attackCooldown = random.nextInt((int) (attackRandom * 10) + 1);
        }

        // === 3) Only Criticals ===
        if (onlyCriticals) {
            boolean canCrit = client.player.fallDistance > 0.0F && !client.player.onGround()
                    && !client.player.onClimbable() && !client.player.isInWater()
                    && !client.player.hasEffect(MobEffects.BLINDNESS)
                    && client.player.getVehicle() == null
                    && !client.player.isSprinting(); // важно: спринт ломает криты
            if (!canCrit) return;
        }

        // === 7) Сброс спринта перед ударом ===
        if (sprintReset) {
            // Запоминаем, были ли зажаты клавиши
            wasSprintKeyDown = client.options.keySprint.isDown();
            wasForwardKeyDown = client.options.keyUp.isDown();

            // Отпускаем
            client.options.keySprint.setDown(false);
            client.options.keyUp.setDown(false);

            // Задержка (1-15 мс)
            try {
                Thread.sleep(sprintResetRandom);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            // Возвращаем, если игрок сам зажимал
            if (wasSprintKeyDown) client.options.keySprint.setDown(true);
            if (wasForwardKeyDown) client.options.keyUp.setDown(true);
        }

        // === Основная атака ===
        if (client.player.getAttackStrengthScale(0.5f) >= 1.0f) {
            // Перед ударом применяем углы к телу (реальные повороты)
            client.player.setYRot(rotations[0]);
            client.player.setXRot(rotations[1]);

            if (client.gameMode != null) {
                client.gameMode.attack(client.player, target);
                client.player.swing(InteractionHand.MAIN_HAND, Player.SwingAnimation.WHACK, true);
            }

            // === 6) Fall One Hit ===
            if (fallOneHit && !client.player.onGround()) {
                hasHitThisFall = true;
            }
        }
    }

    // === 10) Поиск ближайшего игрока ===
    private static Player findNearestTarget(Minecraft client) {
        List<Player> targets = client.level.players().stream()
                .filter(p -> p != client.player)
                .filter(LivingEntity::isAlive)
                .filter(p -> !noFriend || !FriendSyncManager.isFriend(p.getName().getString()))
                .filter(p -> client.player.distanceTo(p) <= rangeAttack)
                .sorted(Comparator.comparingDouble(p -> client.player.distanceTo(p)))
                .collect(Collectors.toList());
        return targets.isEmpty() ? null : targets.get(0);
    }

    // === 9) Random Aim Point ===
    private static Vec3 getRandomAimPoint(LivingEntity target) {
        // Чуть выше нагрудника, но не в голову
        double y = target.getY() + target.getBbHeight() * 0.6;
        double offsetX = (random.nextDouble() - 0.5) * 0.4; // ±0.2 блока
        double offsetZ = (random.nextDouble() - 0.5) * 0.4;
        return new Vec3(target.getX() + offsetX, y, target.getZ() + offsetZ);
    }

    // === 9) Ротация под FunTime (GCD Fix + ограничение скорости) ===
    private static float[] calculateFunTimeRotations(Minecraft client, Vec3 aimPoint) {
        double dx = aimPoint.x - client.player.getX();
        double dy = aimPoint.y - (client.player.getY() + client.player.getEyeHeight());
        double dz = aimPoint.z - client.player.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);

        float targetYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0f;
        float targetPitch = (float) -Math.toDegrees(Math.atan2(dy, dist));

        // Ограничение скорости поворота (как у HT1 игрока)
        float currentYaw = client.player.getYRot();
        float currentPitch = client.player.getXRot();

        float yawDiff = Mth.wrapDegrees(targetYaw - currentYaw);
        float pitchDiff = Mth.wrapDegrees(targetPitch - currentPitch);

        // Максимальный поворот за тик (например, 30 градусов)
        float maxRotation = 30.0f;
        float newYaw = currentYaw + Math.min(Math.abs(yawDiff), maxRotation) * Math.signum(yawDiff);
        float newPitch = currentPitch + Math.min(Math.abs(pitchDiff), maxRotation) * Math.signum(pitchDiff);

        // GCD Fix (округление до 0.15°)
        newYaw = Math.round(newYaw / 0.15f) * 0.15f;
        newPitch = Math.round(newPitch / 0.15f) * 0.15f;

        return new float[]{newYaw, newPitch};
    }

    // === 8) Управление Free Look ===
    public static void toggleFreeLook(Minecraft client) {
        if (client.player == null) return;
        freeLookEnabled = !freeLookEnabled;
        if (freeLookEnabled) {
            freeLookYaw = client.player.getYRot();
            freeLookPitch = client.player.getXRot();
        }
    }
}
