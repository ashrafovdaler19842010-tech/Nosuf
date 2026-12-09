package com.example.client.modules;

import com.example.client.config.AuraConfig;
import com.example.client.rotation.NeuroRotation;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class KillAuraBrain {
    private static boolean hasAttackedThisJump = false;

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || !AuraConfig.enabled) return;

        // 1. Сброс флага атаки ТОЛЬКО при приземлении
        if (mc.player.onGround()) {
            hasAttackedThisJump = false;
        }

        TargetManager.updateTarget();
        LivingEntity target = TargetManager.getCurrentTarget();

        // 2. Если цели нет или она дальше 3 блоков (9.0) - выходим
        if (target == null || target == mc.player || !target.isAlive()) return;
        if (mc.player.distanceToSqr(target) > 9.0) return;

        // 3. Ротация (наводит камеру)
        NeuroRotation.updateRotation();

        // 4. Точный рейкаст: проверяем, куда смотрит камера прямо сейчас
        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        // calculateViewVector берет актуальные углы прямо в эту миллисекунду
        Vec3 lookVec = mc.player.calculateViewVector(mc.player.getXRot(), mc.player.getYRot());
        Vec3 reachVec = eyePos.add(lookVec.scale(3.0));
        AABB targetBox = target.getBoundingBox().inflate(0.1);
        
        // Если луч не пересекает хитбокс игрока (смотрит в стену/воздух) - не бьем
        if (targetBox.clip(eyePos, reachVec).isEmpty()) return;

        // 5. Только криты (падаем, не в воде, не на лестнице)
        boolean falling = mc.player.getDeltaMovement().y < 0;
        boolean canCrit = !mc.player.onGround() && !mc.player.isInWater() && !mc.player.onClimbable();
        
        if (!canCrit || !falling) return;

        // 6. Проверка кулдауна (89% и выше, чтобы не пропустить из-за тиков)
        float progress = mc.player.getAttackStrengthScale(0.5f);
        if (progress < 0.89f) return; 

        // 7. Если уже били в этом прыжке - не бьем (АНТИ-СПАМ)
        if (hasAttackedThisJump) return;

        // 8. УДАР (Имитация клика)
        KillAuraClicker.click(target);
        
        // Блокируем удар до приземления
        hasAttackedThisJump = true;
    }
}
