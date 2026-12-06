package com.example.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;

import java.security.SecureRandom;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

public class KillAuraModule {
    public static boolean enabled = false;
    private static final Minecraft mc = Minecraft.getInstance();

    // === НАСТРОЙКИ (Из GUI) ===
    public static int componentMode = 3; // 0=Smooth, 1=Snap, 2=Legit, 3=FunTime, 4=FunTime Test, 7=SpookyTime, 9=Grim
    public static int headCenteringMode = 0; // 0=Грудь, 1=Шея, 2=Голова
    
    // 5) Радиусы: Attack строго 3.0, PreRange от 2.0 до 6.0
    public static float attackRange = 3.0f; 
    public static float preRange = 4.0f; // Наводка
    
    public static float lazinessH = 5f;
    public static float lazinessV = 5f;
    public static boolean onlyCrits = true;
    public static boolean useSprintReset = true;
    public static int sprintResetType = 0; 
    public static boolean multipointEnabled = true;
    public static float multipointSmoothness = 0.5f;

    // === ВНУТРЕННИЕ ===
    private static LivingEntity target = null;
    private static long lastAttackTime = 0;
    private static int recentHitTime = 0;
    private static int imminentHitTime = 1;
    private static int count = 0;
    private static boolean wasSprinting = false;
    
    private static float lerpYaw = 0.0f;
    private static float lerpPitch = 0.0f;
    private static float lastYaw = 0.0f;
    private static float lastPitch = 0.0f;

    private static float multipointProgress = 0f;
    private static TargetPoint multipointBase = TargetPoint.HEAD;
    private static TargetPoint multipointNext = TargetPoint.TORSO;
    private static long multipointLastSwitch = 0;
    private static float multipointBaseOffset = 0f;

    private static int spookAttackCounter = 0;
    private static boolean spookSwingLeft = true;
    private static long spookSwingTime = 0;
    private static boolean spookSwingActive = false;

    // === ОСНОВНОЙ ЦИКЛ (Вызывается из TemplateModClient) ===
    public static void tick() {
        if (!enabled) {
            target = null;
            return;
        }
        if (mc.player == null || mc.level == null) return;

        updateTarget();
        if (target == null) return;

        updateRotation();
        updateAttack();
    }

    // === 5) ЛОГИКА ПОИСКА ЦЕЛИ И РАДИУСОВ ===
    private static void updateTarget() {
        // Наводка работает в пределах preRange
        List<Player> targets = mc.level.players().stream()
                .filter(p -> p != mc.player && p.isAlive())
                .filter(p -> !FriendSyncManager.isFriend(p.getName().getString()))
                .filter(p -> mc.player.distanceTo(p) <= preRange)
                .sorted(Comparator.comparingDouble(p -> mc.player.distanceTo(p)))
                .collect(Collectors.toList());
        target = targets.isEmpty() ? null : targets.get(0);
    }

    private static boolean rayTrace() {
        // Атака работает только если цель в пределах attackRange (3.0)
        return mc.player.distanceTo(target) <= attackRange && mc.crosshairPickEntity == target;
    }

    // === 4) РОТАЦИИ (Полный порт из TokyoWare) ===
    private static void updateRotation() {
        updateMultipoint();

        Vec3 targetPos = multipointEnabled ? getMultipointPosition(target) : target.position();
        Vec3 eyePos = mc.player.getEyePosition();
        
        double dx = targetPos.x - eyePos.x;
        double dy = targetPos.y - eyePos.y;
        double dz = targetPos.z - eyePos.z;
        double dist = Math.sqrt(dx * dx + dz * dz);

        float rawYaw = (float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0f;
        float rawPitch = (float) -Math.toDegrees(Math.atan2(dy, dist));

        float aimHeightOffset = headCenteringMode == 0 ? 9.0f : headCenteringMode == 1 ? 4.0f : 0.0f;
        float distance = (float) mc.player.distanceTo(target);
        float maxPitchOffset = 20.0f;
        float pitchOffset = Mth.clamp(1.5f * (attackRange - distance) / attackRange * maxPitchOffset, 0.0f, maxPitchOffset);

        float gcd = getGCD();
        float smoothSpeed = multipointEnabled ? randomLerp(0.15F, 0.25F) * multipointSmoothness : randomLerp(0.2F, 0.3F);

        // Применяем ротации (как в исходнике)
        if (componentMode == 3) { // FunTime
            float yawDelta = Mth.wrapDegrees(rawYaw - mc.player.getYRot());
            float pitchDelta = Mth.wrapDegrees(rawPitch + aimHeightOffset - mc.player.getXRot());
            float yawSpeed = Math.min(Math.max(Math.abs(yawDelta), 1.0f), 80.0f * 2.5f);
            float pitchSpeed = Math.min(Math.max(Math.abs(pitchDelta), 1.0f), 35.0f * 2.5f);
            float yaw = mc.player.getYRot() + (yawDelta > 0 ? yawSpeed : -yawSpeed);
            float pitch = Mth.clamp(mc.player.getXRot() + (pitchDelta > 0 ? pitchSpeed : -pitchSpeed), -89.0f, 89.0f);

            float shakeIntensity = 0.2f;
            if (mc.player.tickCount % Math.max(1, (int) (0.02f * 10)) == 0) {
                yaw += (float) (Math.random() - 0.1) * shakeIntensity;
                pitch += (float) (Math.random() - 0.5) * shakeIntensity;
            }
            float circleAmplitude = 13.4f;
            float circleSpeed = 1.2f;
            float time = mc.player.tickCount * circleSpeed;
            yaw += (float) Math.sin(time) * circleAmplitude;
            pitch += (float) Math.cos(time) * circleAmplitude;

            yaw -= (yaw - mc.player.getYRot()) % (gcd * (float)(Math.random() * 0.01f + 0.995f));
            pitch -= (pitch - mc.player.getXRot()) % (gcd * (float)(Math.random() * 0.01f + 0.995f));

            yaw = mc.player.getYRot() + Mth.clamp(yaw - mc.player.getYRot(), -46.0f, 46.0f);
            pitch = Mth.clamp(mc.player.getXRot() + Mth.clamp(pitch - mc.player.getXRot(), -42.0f, 42.0f), -89.0f, 89.0f);

            applyRotationToBody(yaw, pitch);
            
        } else if (componentMode == 9) { // Grim
            float yawDelta = Mth.wrapDegrees(rawYaw - mc.player.getYRot());
            float pitchDelta = Mth.wrapDegrees(rawPitch + aimHeightOffset - mc.player.getXRot());
            float clampedYaw = Math.min(Math.max(Math.abs(yawDelta), 1.0F), 80.0F);
            float clampedPitch = Math.min(Math.max(Math.abs(pitchDelta), 1.0F), 35.0F);

            if (Math.abs(clampedYaw - lastYaw) <= 3.0F) clampedYaw = lastYaw + 3.1F;

            float yaw = mc.player.getYRot() + (yawDelta > 0.0F ? clampedYaw : -clampedYaw);
            float pitch = Mth.clamp(mc.player.getXRot() + (pitchDelta > 0.0F ? clampedPitch : -clampedPitch), -89.0F, 89.0F);

            yaw -= (yaw - mc.player.getYRot()) % gcd;
            pitch -= (pitch - mc.player.getXRot()) % gcd;

            lastYaw = clampedYaw;
            lastPitch = clampedPitch;
            applyRotationToBody(yaw, pitch);

        } else if (componentMode == 7) { // SpookyTime
            long time = System.currentTimeMillis() % 15000;
            float randomShakeX = (float) (Math.sin(time / 2000.0) * 5.0);
            float randomShakeY = (float) (Math.cos(time / 1000.0) * 3.0);
            float shakeFactor = (float) Math.sin(time / 1400.0) * 7.0f;
            
            float shakeX = lerp(0, randomShakeX * shakeFactor, 0.3f);
            float shakeY = lerp(0, randomShakeY * shakeFactor, 0.7f);

            float swingYaw = 0;
            if (spookSwingActive) {
                long now = System.currentTimeMillis();
                if (now - spookSwingTime < 150) swingYaw = spookSwingLeft ? -30f : 30f;
                else spookSwingActive = false;
            }

            lerpYaw = wrapLerp(smoothSpeed, lerpYaw, Mth.wrapDegrees(rawYaw + shakeX + swingYaw));
            lerpPitch = wrapLerp(smoothSpeed, lerpPitch, Mth.clamp(rawPitch + shakeY + aimHeightOffset + pitchOffset, -90F, 90F));
            applyRotationToBody(lerpYaw, lerpPitch);

        } else if (componentMode == 1) { // Snap
            lerpYaw = wrapLerp(smoothSpeed, lerpYaw, Mth.wrapDegrees(rawYaw));
            lerpPitch = wrapLerp(smoothSpeed, lerpPitch, Mth.clamp(rawPitch + aimHeightOffset + pitchOffset, -90F, 90F));
            applyRotationToBody(lerpYaw, lerpPitch);
            
        } else { // Smooth (по умолчанию)
            lerpYaw = wrapLerp(smoothSpeed, lerpYaw, Mth.wrapDegrees(rawYaw));
            lerpPitch = wrapLerp(smoothSpeed, lerpPitch, Mth.clamp(rawPitch + aimHeightOffset + pitchOffset, -90F, 90F));
            applyRotationToBody(lerpYaw, lerpPitch);
        }
    }

    // === 3) ПРИМЕНЕНИЕ РОТАЦИИ (ТОЛЬКО К ТЕЛУ, ЧТОБЫ НЕ ЛОМАТЬ FREE LOOK) ===
    private static void applyRotationToBody(float yaw, float pitch) {
        mc.player.setYRot(yaw);
        mc.player.setXRot(Mth.clamp(pitch, -90f, 90f));
    }

    // === 1) + 2) АТАКА И СБРОС СПРИНТА ===
    private static void updateAttack() {
        if (shouldAttack() && rayTrace()) {
            wasSprinting = mc.player.isSprinting();
            
            // 2) Сброс спринта (правильный для 26.3)
            if (useSprintReset && wasSprinting) {
                boolean isPhysSprint = mc.options.keySprint.isDown();
                boolean isPhysForward = mc.options.keyUp.isDown();

                mc.player.setSprinting(false);
                mc.options.keySprint.setDown(false);
                mc.options.keyUp.setDown(false);

                try { Thread.sleep(ThreadLocalRandom.current().nextInt(1, 15)); } catch (InterruptedException ignored) {}

                if (isPhysSprint) {
                    mc.player.setSprinting(true);
                    mc.options.keySprint.setDown(true);
                }
                if (isPhysForward) mc.options.keyUp.setDown(true);
            }

            // 1) Сама атака (БЕЗ swing(), чтобы не было двойной анимации)
            if (mc.gameMode != null) {
                mc.gameMode.attack(mc.player, target);
            }
            
            lastAttackTime = System.currentTimeMillis();
            count = (count + 1) % 2;
            recentHitTime = (int) System.currentTimeMillis();
            
            if (componentMode == 7) {
                spookAttackCounter++;
                if (spookAttackCounter >= 3) {
                    spookSwingActive = true; spookSwingTime = System.currentTimeMillis();
                    spookSwingLeft = !spookSwingLeft; spookAttackCounter = 0;
                }
            }
        }
    }

    private static boolean shouldAttack() {
        if (mc.player.getAttackStrengthScale(1.5F) < 0.93F) return false;

        boolean isInLiquid = mc.player.isSwimming() || mc.player.isInWater() || mc.player.isInLava();
        if (isInLiquid) return false;

        boolean canDefaultCrit = mc.player.fallDistance > 0 && !mc.player.onGround() && !mc.player.onClimbable();
        if (onlyCrits) return canDefaultCrit;
        return true;
    }

    // === МУЛЬТИПОИНТЫ ===
    private static void updateMultipoint() {
        if (!multipointEnabled) return;
        long now = System.currentTimeMillis();
        float switchTime = 800 + (float) (Math.sin(now / 1200.0 + multipointBaseOffset) * 150);
        float delta = Math.min(1f, (now - multipointLastSwitch) / switchTime);
        multipointProgress = cubicEaseInOut(delta);
        if (delta >= 1f) {
            multipointBase = multipointNext;
            TargetPoint[] points = TargetPoint.values();
            TargetPoint next;
            do { next = points[ThreadLocalRandom.current().nextInt(points.length)]; } while (next == multipointBase);
            multipointNext = next;
            multipointBaseOffset = ThreadLocalRandom.current().nextFloat() * 1000f;
            multipointLastSwitch = now;
            multipointProgress = 0f;
        }
    }

    private static Vec3 getMultipointPosition(Entity target) {
        if (target == null || !multipointEnabled) return getTargetPointPosition(target, headCenteringMode == 0 ? TargetPoint.TORSO : TargetPoint.HEAD);
        float t = multipointProgress;
        Vec3 from = getTargetPointPosition(target, multipointBase);
        Vec3 to = getTargetPointPosition(target, multipointNext);
        Vec3 base = from.add(to.subtract(from).scale(t));
        long time = System.currentTimeMillis();
        double sinX = Math.sin(time / 400.0 + multipointBaseOffset) * 0.15 * target.getBbWidth();
        double sinY = Math.cos(time / 480.0 + multipointBaseOffset) * 0.12 * target.getBbHeight();
        double randX = Math.sin(time / 200.0 + multipointBaseOffset * 1.5) * 0.08 * target.getBbWidth();
        double randY = Math.cos(time / 240.0 + multipointBaseOffset * 2) * 0.06 * target.getBbHeight();
        return base.add(sinX + randX, sinY + randY, 0);
    }

    private static Vec3 getTargetPointPosition(Entity target, TargetPoint point) {
        if (target == null) return Vec3.ZERO;
        Vec3 basePos = target.position();
        float entityHeight = target.getBbHeight();
        float entityWidth = target.getBbWidth() / 2.0F;
        return switch (point) {
            case HEAD -> basePos.add(0, entityHeight * 0.85, 0);
            case LEFT_ARM -> basePos.add(entityWidth * 0.8, entityHeight * 0.65, 0);
            case RIGHT_ARM -> basePos.add(-entityWidth * 0.8, entityHeight * 0.65, 0);
            case TORSO -> basePos.add(0, entityHeight * 0.5, 0);
            case LEGS -> basePos.add(0, entityHeight * 0.2, 0);
        };
    }

    // === УТИЛИТЫ ===
    private static float wrapLerp(float step, float input, float target) {
        return input + step * Mth.wrapDegrees(target - input);
    }

    private static float randomLerp(float min, float max) {
        return min + new SecureRandom().nextFloat() * (max - min);
    }

    private static float lerp(float a, float b, float t) {
        return a + (b - a) * t;
    }

    private static float cubicEaseInOut(float t) {
        return t < 0.5f ? 4f * t * t * t : 1f - (float) Math.pow(-2f * t + 2f, 3f) / 2f;
    }

    private static float getGCD() {
        double sensitivity = mc.options.sensitivity().get();
        double f = sensitivity * 0.6 + 0.2;
        return (float) (f * f * f * 8.0 * 0.15);
    }

    public static void toggleFreeLook() {
        if (mc.player == null) return;
        freeLookEnabled = !freeLookEnabled;
        if (freeLookEnabled) {
            freeLookYaw = mc.player.getYRot();
            freeLookPitch = mc.player.getXRot();
        }
    }

    public static boolean freeLookEnabled = false;
    public static float freeLookYaw = 0.0f;
    public static float freeLookPitch = 0.0f;

    public enum TargetPoint { HEAD, LEFT_ARM, RIGHT_ARM, TORSO, LEGS }
}
