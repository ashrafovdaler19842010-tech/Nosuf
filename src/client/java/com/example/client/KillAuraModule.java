package com.example.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;
import net.minecraft.client.KeyMapping;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.level.material.FluidTags;

import java.security.SecureRandom;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

public class KillAuraModule {
    public static boolean enabled = false;
    private static final Minecraft mc = Minecraft.getInstance();

    // ================= НАСТРОЙКИ (Аналог ModeSetting/SliderSetting из исходника) =================
    // Тип наводки: 0=Smooth, 1=Snap, 2=Legit, 3=FunTime, 4=FunTime Test, 5=FunTimeSmooth, 6=HolyWorld, 7=SpookyTime, 8=ReallyWorld, 9=Grim, 10=Grim 2, 11=Vulcan, 12=HvH, 13=FunSkyHvH
    public static int componentMode = 3; 
    public static int headCenteringMode = 0; // 0=Грудь, 1=Шея, 2=Голова
    public static int movementCorrectionMode = 0; // 0=Незаметная, 1=Сфокусированная
    
    public static float fov = 70f;
    public static float attackRange = 3.0f;
    public static float preRange = 1.0f;
    public static float lazinessH = 5f;
    public static float lazinessV = 5f;
    
    public static float fantimeVibeNoise = 1.0f;
    public static float fantimeVibeSmoothness = 0.5f;
    public static float fantimeVibeShakeIntensity = 0.5f;
    
    public static int attackMode = 0; // 0=1.9, 1=1.8
    public static float dynamicCps = 12f;
    
    public static boolean onlyCrits = true;
    public static boolean smartCrits = false;
    public static boolean randomCrits = false;
    public static boolean autoJump = false;
    
    public static boolean useSprintReset = true;
    public static int sprintResetType = 0; // 0=Обычный, 1=Легитный
    
    public static boolean noRotationWhenAimed = false;
    public static boolean multipointEnabled = true;
    public static float multipointSmoothness = 0.5f;
    
    public static boolean displayFovCheck = true;
    public static boolean notAttackWhenEat = true;
    public static boolean onlyWeapon = false;
    public static boolean disableOnDeath = false;
    public static boolean movementCorrectionCheck = true;

    // ================= ВНУТРЕННИЕ ПЕРЕМЕННЫЕ =================
    private static LivingEntity target = null;
    private static int recentHitTime = 0;
    private static final int imminentHitTime = 1;
    private static Vec3 lastTargetPos = Vec3.ZERO;
    private static Vec3 lastTargetVelocity = Vec3.ZERO;
    private static float adaptSmoothness = 0.5f;
    private static int hitCounter = 0;
    private static long shakeStartTime = 0;
    private static float pizdeckolbasitLagosa = ThreadLocalRandom.current().nextFloat(50, 70);
    private static long lastFrequencyUpdate = System.currentTimeMillis();
    private static float combatAggressiveness = 0.5f;
    private static boolean shouldSnapBack = false;

    private static TargetPoint currentTargetPoint = TargetPoint.HEAD;
    private static int attackCounter = 0;
    
    private static boolean isRotating = false;
    private static float targetYaw = 0.0f;
    private static float targetPitch = 0.0f;
    private static float startYaw = 0.0f;
    private static float startPitch = 0.0f;
    private static float rotationDuration = 0f;

    private static long lastAttackTime = 0;
    private static long lastClickTime = 0;

    // --- Для плавных мультипоинтов ---
    private static float multipointProgress = 0f;
    private static TargetPoint multipointBase = TargetPoint.HEAD;
    private static TargetPoint multipointNext = TargetPoint.TORSO;
    private static long multipointLastSwitch = 0;
    private static float multipointBaseOffset = 0f;

    // --- Рандомизация кд для атак ---
    private static int spookAttackCounter = 0;
    private static boolean spookSwingLeft = true;
    private static long spookSwingTime = 0;
    private static boolean spookSwingActive = false;

    private static boolean canCrit;
    private static boolean wasSprinting;
    private static float lerpYaw = 0.0f;
    private static float lerpPitch = 0.0f;
    private static int count = 0;
    private static float lastYaw = 0.0f;
    private static float lastPitch = 0.0f;

    // ================= ОСНОВНОЙ ЦИКЛ (UpdateEvent) =================
    public static void tick() {
        if (!enabled) {
            target = null;
            return;
        }
        if (mc.player == null || mc.level == null) return;
        if (disableOnDeath && (mc.player.isDeadOrDying() || mc.player.isSpectator())) {
            enabled = false;
            return;
        }

        updateTarget();
        if (target == null) return;

        if (checkReturn()) return;
        updateRotation();
        updateAttack();
    }

    // ================= ТАРГЕТИНГ =================
    private static void updateTarget() {
        target = findTarget(attackRange + preRange);
    }

    private static LivingEntity findTarget(double range) {
        List<Player> targets = mc.level.players().stream()
                .filter(p -> p != mc.player && p.isAlive())
                .filter(p -> !FriendSyncManager.isFriend(p.getName().getString())) // Замена Friends.get().shouldAttack
                .filter(p -> mc.player.distanceTo(p) <= range)
                .sorted(Comparator.comparingDouble(p -> mc.player.distanceTo(p)))
                .collect(Collectors.toList());
        return targets.isEmpty() ? null : targets.get(0);
    }

    private static double getStrictDistance(Entity entity) {
        if (entity == null) return 0;
        return mc.player.distanceTo(entity);
    }

    private static boolean rayTrace() {
        return mc.crosshairPickEntity == target || getStrictDistance(target) <= attackRange;
    }

    private static boolean checkReturn() {
        return (mc.player.isUsingItem() && notAttackWhenEat) ||
               (!(mc.player.getMainHandItem().getItem() instanceof AxeItem || mc.player.getMainHandItem().getItem() instanceof SwordItem) && onlyWeapon);
    }

    // ================= РОТАЦИИ (Полный порт) =================
    private static void updateRotation() {
        boolean canHitTarget = getStrictDistance(target) <= attackRange && shouldAttack();
        if (noRotationWhenAimed && canHitTarget) return;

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
        float distance = (float) getStrictDistance(target);
        float maxPitchOffset = 20.0f;
        float pitchOffset = Mth.clamp(1.5f * (attackRange - distance) / attackRange * maxPitchOffset, 0.0f, maxPitchOffset);

        float gcd = getGCD();
        float smoothSpeed = multipointEnabled ? randomLerp(0.15F, 0.25F) * multipointSmoothness : randomLerp(0.2F, 0.3F);

        // Переключение режимов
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

            lerpYaw = yaw;
            lerpPitch = pitch;
            applyRotationToBody(yaw, pitch);
            
        } else if (componentMode == 9 || componentMode == 10) { // Grim
            float yawDelta = Mth.wrapDegrees(rawYaw - mc.player.getYRot());
            float pitchDelta = Mth.wrapDegrees(rawPitch + aimHeightOffset - mc.player.getXRot());
            float clampedYaw = Math.min(Math.max(Math.abs(yawDelta), 1.0F), componentMode == 9 ? 80.0F : 80.0F);
            float clampedPitch = Math.min(Math.max(Math.abs(pitchDelta), 1.0F), 35.0F);

            if (Math.abs(clampedYaw - lastYaw) <= 3.0F) clampedYaw = lastYaw + 3.1F;

            float yaw = mc.player.getYRot() + (yawDelta > 0.0F ? clampedYaw : -clampedYaw);
            float pitch = Mth.clamp(mc.player.getXRot() + (pitchDelta > 0.0F ? clampedPitch : -clampedPitch), -89.0F, 89.0F);

            yaw -= (yaw - mc.player.getYRot()) % gcd;
            pitch -= (pitch - mc.player.getXRot()) % gcd;

            lerpYaw = yaw;
            lerpPitch = pitch;
            lastYaw = clampedYaw;
            lastPitch = clampedPitch;
            applyRotationToBody(yaw, pitch);

        } else if (componentMode == 11) { // Vulcan
            float speed = new SecureRandom().nextBoolean() ? randomLerp(0.3F, 0.4F) : randomLerp(0.5F, 0.6F);
            float cos = (float) Math.cos(System.currentTimeMillis() / 100D);
            float sin = (float) Math.sin(System.currentTimeMillis() / 100D);
            float yaw = (float) Math.ceil(randomLerp(6F, 12) * cos + (1F - cooldownFromLastSwing()) * (randomLerp(60, 90) * (count == 0 ? 1 : -1)));
            float pitch = (float) Math.ceil(randomLerp(6F, 12) * sin + (1F - cooldownFromLastSwing()) * (randomLerp(15, 45) * (count == 0 ? 1 : -1)));

            long time = System.currentTimeMillis() % 1000;
            float shakeFactor = (float) Math.sin(time / 45.0) * 2.5f;
            float shakeX = shakeFactor + (float) (Math.random() * 1.5f - 0.75f) + randomLerp(1.5f, 3.5f);
            float shakeY = shakeFactor * 0.5f + (float) (Math.random() * 1.0f - 0.5f) + randomLerp(0.5f, 2.0f);

            lerpYaw = wrapLerp(speed, lerpYaw, Mth.wrapDegrees(rawYaw + shakeX));
            lerpPitch = wrapLerp(speed / 2F, lerpPitch, Mth.clamp(rawPitch + shakeY, -60F, 60F));

            applyRotationToBody(mc.player.getYRot() + Mth.wrapDegrees(lerpYaw) - Mth.wrapDegrees(mc.player.getYRot()), 
                                mc.player.getXRot() + Mth.wrapDegrees(lerpPitch) - Mth.wrapDegrees(mc.player.getXRot()));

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

        } else if (componentMode == 2) { // Legit
            float targetYaw2 = rawYaw + ThreadLocalRandom.current().nextFloat(-0.4f, 0.4f);
            float targetPitch2 = Mth.clamp(rawPitch + pitchOffset + ThreadLocalRandom.current().nextFloat(-0.2f, 0.2f), -90F, 90F);
            long time = System.currentTimeMillis() % 1000;
            float shake = (float) Math.sin(time / 200.0) * 0.5f;
            applyRotationToBody(smoothRotation(mc.player.getYRot(), targetYaw2 + shake, lazinessH), 
                                smoothRotation(mc.player.getXRot(), targetPitch2 + shake * 0.5f, lazinessV));

        } else if (componentMode == 1) { // Snap
            lerpYaw = wrapLerp(smoothSpeed, lerpYaw, Mth.wrapDegrees(rawYaw));
            lerpPitch = wrapLerp(smoothSpeed, lerpPitch, Mth.clamp(rawPitch + aimHeightOffset + pitchOffset, -90F, 90F));
            applyRotationToBody(lerpYaw, lerpPitch);
            
        } else { // По умолчанию (Smooth)
            lerpYaw = wrapLerp(smoothSpeed, lerpYaw, Mth.wrapDegrees(rawYaw));
            lerpPitch = wrapLerp(smoothSpeed, lerpPitch, Mth.clamp(rawPitch + aimHeightOffset + pitchOffset, -90F, 90F));
            applyRotationToBody(lerpYaw, lerpPitch);
        }
    }

    // ================= МУЛЬТИПОИНТЫ =================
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

    // ================= ЛОГИКА АТАКИ (Триггер-бот) =================
    private static void updateAttack() {
        if (shouldAttack() && rayTrace() && getStrictDistance(target) < attackRange) {
            wasSprinting = mc.player.isSprinting();
            
            if (useSprintReset && wasSprinting) {
                // Проверяем физическое нажатие клавиш перед сбросом
                boolean isPhysSprint = mc.options.keySprint.isDown();
                boolean isPhysForward = mc.options.keyUp.isDown();

                if (sprintResetType == 0) mc.player.setSprinting(false); // Обычный
                else mc.player.setSprinting(false); // Легитный (упрощенно)
                
                mc.options.keySprint.setDown(false);
                mc.options.keyUp.setDown(false);

                try { Thread.sleep(ThreadLocalRandom.current().nextInt(1, 15)); } catch (InterruptedException ignored) {}

                if (isPhysSprint) {
                    mc.player.setSprinting(true);
                    mc.options.keySprint.setDown(true);
                }
                if (isPhysForward) mc.options.keyUp.setDown(true);
            }

            attackEntity(target);
            count = (count + 1) % 2;
            recentHitTime = (int) System.currentTimeMillis();
        }
    }

    private static void attackEntity(Entity entity) {
        long currentTime = System.currentTimeMillis();
        if (attackMode == 0 && currentTime - lastAttackTime < 500) return;

        if (componentMode == 7) { // SpookyTime
            spookAttackCounter++;
            if (spookAttackCounter >= 3) {
                spookSwingActive = true; spookSwingTime = System.currentTimeMillis();
                spookSwingLeft = !spookSwingLeft; spookAttackCounter = 0;
            }
        }

        // Принудительный доворот перед ударом
        if (multipointEnabled) {
            float recoilYaw = randomLerp(-10F, 10F) * multipointSmoothness;
            float recoilPitch = randomLerp(-5F, 5F) * multipointSmoothness;
            applyRotationToBody(lerpYaw + recoilYaw, Mth.clamp(lerpPitch + recoilPitch, -90F, 90F));
        } else {
            applyRotationToBody(target);
        }

        mc.gameMode.attack(mc.player, entity);
        mc.player.swing(InteractionHand.MAIN_HAND, true); // В 26.3 атака сама свайпает, но для надежности дублируем
        lastAttackTime = System.currentTimeMillis();
    }

    private static boolean shouldAttack() {
        if (mc.player.getAttackStrengthScale(1.5F) < 0.93F) return false;

        boolean isInLiquid = mc.player.isSwimming() || mc.player.isInWater() || mc.player.isInLava();
        if (isInLiquid) return false;

        boolean canDefaultCrit = mc.player.fallDistance > 0 && !mc.player.onGround() && !mc.player.onClimbable();
        if (onlyCrits && !smartCrits && !randomCrits) return canDefaultCrit;

        if (smartCrits) return canDefaultCrit || (mc.player.onGround() && mc.player.horizontalCollision);
        if (randomCrits) return canDefaultCrit || (ThreadLocalRandom.current().nextFloat() < 0.3f);
        return true;
    }

    private static boolean shouldCritical() {
        boolean isDeBuffed = mc.player.hasEffect(MobEffects.LEVITATION) || mc.player.hasEffect(MobEffects.BLINDNESS) || mc.player.hasEffect(MobEffects.SLOW_FALLING);
        boolean isInLiquid = mc.player.isSwimming() || mc.player.isInWater() || mc.player.isInLava();
        boolean isFlying = mc.player.getAbilities().flying || mc.player.isFallFlying();
        boolean isClimbing = mc.player.onClimbable();
        boolean isCantJump = mc.player.isPassenger();
        return !(isDeBuffed || isInLiquid || isFlying || isClimbing || isCantJump);
    }

    // ================= УТИЛИТЫ =================
    private static void applyRotationToBody(float yaw, float pitch) {
        mc.player.setYRot(yaw);
        mc.player.setXRot(Mth.clamp(pitch, -90f, 90f));
    }

    private static void applyRotationToBody(LivingEntity entity) {
        if (entity == null) return;
        Vec3 targetPos = multipointEnabled ? getMultipointPosition(entity) : entity.position();
        Vec3 eyePos = mc.player.getEyePosition();
        double dx = targetPos.x - eyePos.x; double dy = targetPos.y - eyePos.y; double dz = targetPos.z - eyePos.z;
        double dist = Math.sqrt(dx * dx + dz * dz);
        applyRotationToBody((float) Math.toDegrees(Math.atan2(dz, dx)) - 90.0f, (float) -Math.toDegrees(Math.atan2(dy, dist)));
    }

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

    private static float smoothRotation(float currentAngle, double targetAngle, float smoothFactor) {
        float angleDifference = (float) Mth.wrapDegrees(targetAngle - currentAngle);
        float adjustmentSpeed = Math.abs(angleDifference / smoothFactor);
        float angleAdjustment = (adjustmentSpeed * Math.signum(angleDifference));
        if (Math.abs(angleAdjustment) > Math.abs(angleDifference)) angleAdjustment = angleDifference;
        return currentAngle + angleAdjustment;
    }

    private static float cooldownFromLastSwing() {
        return Mth.clamp((mc.player.getAttackStrengthScale(1.0f)) / randomLerp(8, 12), 0.0F, 1.0F);
    }

    private static float getGCD() {
        double sensitivity = mc.options.sensitivity().get();
        double f = sensitivity * 0.6 + 0.2;
        return (float) (f * f * f * 8.0 * 0.15);
    }

    public enum TargetPoint { HEAD, LEFT_ARM, RIGHT_ARM, TORSO, LEGS }
}
