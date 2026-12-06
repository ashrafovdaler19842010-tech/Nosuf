package com.example.client.killaura;

import com.example.client.killaura.utils.FreeLookManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;
import java.util.concurrent.ThreadLocalRandom;

public class TriggerBotManager {
    private static final Minecraft mc = Minecraft.getInstance();
    
    public static boolean useSprintReset = true;
    public static int sprintResetType = 0; // 0=Normal, 1=Legit
    public static boolean fallOneHit = false; 
    public static boolean onlyCrits = true;
    public static float attackRange = 3.0f;
    public static boolean freeLookSetting = true;

    private static boolean hasHitThisFall = false;

    public static void update() {
        LivingEntity target = TargetManager.target;
        if (target == null) {
            hasHitThisFall = false;
            return;
        }

        // 1. Проверка: не открыт ли экран и не используется ли предмет (античит палит атаку в инвентаре)
        if (mc.gui.screen() != null || mc.player.isUsingItem()) return;

        // 2. Строгая проверка дистанции (не дальше 3 блоков)
        if (mc.player.distanceTo(target) > attackRange) return;

        // 3. Проверка кулдауна атаки (как в Meteorist, чтобы не было Packet Abuse)
        if (mc.player.getAttackStrengthScale(1.5F) < 0.93F) return;

        // 4. Проверка рейкаста: бьем ТОЛЬКО если прицел реально пересекает хитбокс цели
        // Если нет прямого попадания, античит может расценить это как Reach/KillAura
        boolean isLookingAtTarget = mc.crosshairPickEntity == target;
        if (!isLookingAtTarget) {
            // Опционально: здесь можно сделать плавный доворот, если цель чуть в стороне
            return;
        }

        // 5. Только криты
        if (onlyCrits) {
            boolean canCrit = mc.player.fallDistance > 0 && !mc.player.onGround() && !mc.player.onClimbable() && !mc.player.isInWater();
            if (!canCrit) return;
        }

        // 6. Fall One Hit (Один удар за прыжок)
        if (fallOneHit) {
            if (mc.player.onGround()) {
                hasHitThisFall = false;
            } else {
                if (hasHitThisFall) return;
            }
        }

        // 7. САМА АТАКА (Сначала отправляем пакет атаки, чтобы не нарушать Action Interact Order)
        mc.gameMode.attack(mc.player, target);
        mc.player.swing(InteractionHand.MAIN_HAND, mc.player.getMainHandItem().getAttackAnimation(), false);

        // 8. СБРОС СПРИНТА (Только ПОСЛЕ пакета атаки, чтобы античит видел правильный порядок)
        if (useSprintReset && mc.player.isSprinting()) {
            boolean wasSprint = mc.options.keySprint.isDown();
            boolean wasForward = mc.options.keyUp.isDown();

            mc.player.setSprinting(false);
            mc.options.keySprint.setDown(false);
            mc.options.keyUp.setDown(false);

            try { Thread.sleep(ThreadLocalRandom.current().nextInt(5, 15)); } catch (InterruptedException ignored) {}

            if (wasSprint) {
                mc.player.setSprinting(true);
                mc.options.keySprint.setDown(true);
            }
            if (wasForward) mc.options.keyUp.setDown(true);
        }

        if (fallOneHit && !mc.player.onGround()) {
            hasHitThisFall = true;
        }
    }
}
