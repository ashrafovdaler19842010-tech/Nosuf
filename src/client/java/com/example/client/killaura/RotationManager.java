package com.example.client.killaura;

import com.example.client.killaura.multipoints.MultipointManager;
import com.example.client.killaura.rotations.FunTimeRotation;
import com.example.client.killaura.rotations.IRotation;
import com.example.client.killaura.rotations.SnapRotation;
import com.example.client.killaura.utils.RotationUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class RotationManager {
    private static final Minecraft mc = Minecraft.getInstance();
    
    public static int rotationMode = 0; // 0 = FunTime, 1 = Snap
    
    private static final IRotation FUN_TIME = new FunTimeRotation();
    private static final IRotation SNAP = new SnapRotation();

    public static void updateRotation(LivingEntity target) {
        if (target == null) return;

        Vec3 eyePos = mc.player.getEyePosition();
        Vec3 aimPoint = MultipointManager.getAimPoint(target);

        float[] targetAngles = RotationUtils.calculateAngles(eyePos, aimPoint);
        float targetYaw = targetAngles[0];
        float targetPitch = targetAngles[1];

        targetPitch = Math.max(-89f, Math.min(89f, targetPitch));

        IRotation rotation = switch (rotationMode) {
            case 1 -> SNAP;
            default -> FUN_TIME;
        };

        float[] finalAngles = rotation.calculate(targetYaw, targetPitch, mc.player.getYRot(), mc.player.getXRot());
        
        // Применяем ТОЛЬКО К ТЕЛУ (не ломает Free Look)
        mc.player.setYRot(finalAngles[0]);
        mc.player.setXRot(finalAngles[1]);
    }
}
