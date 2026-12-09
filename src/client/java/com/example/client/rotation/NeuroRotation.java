package com.example.client.rotation;

import com.example.client.config.AuraConfig;
import com.example.client.modules.TargetManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class NeuroRotation {
    private static AimPattern activePattern = null;
    private static int playIndex = 0;

    // Увеличенные скорости
    private static final float YAW_SPEED_1 = 0.45f;
    private static final float YAW_SPEED_2 = 0.85f;
    private static final float PITCH_SPEED_1 = 0.35f;
    private static final float PITCH_SPEED_2 = 0.75f;

    public static void updateRotation() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        LivingEntity target = TargetManager.getCurrentTarget();
        if (target == null || !AuraConfig.enabled) return;

        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        Vec3 targetPos = TargetManager.getClosestHitboxPoint(target, eyePos);

        double dx = targetPos.x - eyePos.x;
        double dy = targetPos.y - eyePos.y;
        double dz = targetPos.z - eyePos.z;
        double dist = Math.sqrt(dx * dx + dz * dz);

        float idealYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0F);
        float idealPitch = (float) (-Math.toDegrees(Math.atan2(dy, dist)));

        float currentErrorYaw = Mth.wrapDegrees(idealYaw - mc.player.getYRot());
        float currentErrorPitch = Mth.wrapDegrees(idealPitch - mc.player.getXRot());

        float absYaw = Math.abs(currentErrorYaw);
        float absPitch = Math.abs(currentErrorPitch);

        // Динамическая скорость (очень быстро издалека, плавно вблизи)
        float speedYaw = Mth.lerp(Math.min(absYaw / 25.0f, 1.0f), YAW_SPEED_1, YAW_SPEED_2);
        float speedPitch = Mth.lerp(Math.min(absPitch / 15.0f, 1.0f), PITCH_SPEED_1, PITCH_SPEED_2);

        float assistYaw = currentErrorYaw * speedYaw;
        float assistPitch = currentErrorPitch * speedPitch;

        // Паттерны добавляют микро-шум (до 0.5 градуса)
        if (activePattern == null || playIndex >= activePattern.steps.size()) {
            activePattern = AimRecorder.patterns.stream()
                    .filter(p -> Math.abs(p.startYawDiff - currentErrorYaw) < 30.0f)
                    .findFirst().orElse(null);
            if (activePattern != null) playIndex = 0;
        }

        float finalDeltaYaw = assistYaw;
        float finalDeltaPitch = assistPitch;

        if (activePattern != null && playIndex < activePattern.steps.size()) {
            float[] step = activePattern.steps.get(playIndex);
            finalDeltaYaw += Mth.clamp(step[0], -0.5f, 0.5f);
            finalDeltaPitch += Mth.clamp(step[1], -0.5f, 0.5f);
            playIndex++;
        }

        // ОБХОД: ShortStop (3% шанс пропустить тик)
        if (Math.random() < 0.03 && absYaw > 5.0f) {
            return; 
        }

        float newYaw = mc.player.getYRot() + finalDeltaYaw;
        float newPitch = mc.player.getXRot() + finalDeltaPitch;

        newYaw = Math.round(newYaw / 0.15f) * 0.15f;
        newPitch = Math.round(newPitch / 0.15f) * 0.15f;

        mc.player.setYRot(newYaw);
        mc.player.setXRot(Mth.clamp(newPitch, -90.0f, 90.0f));
        mc.player.yBodyRot = newYaw;
        mc.player.yHeadRot = newYaw;
    }

    public static void reset() {
        activePattern = null;
        playIndex = 0;
    }
}
