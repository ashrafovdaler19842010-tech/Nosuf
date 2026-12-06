package com.example.client.killaura;

import com.example.client.killaura.multipoints.MultipointManager;
import com.example.client.killaura.rotations.*;
import com.example.client.killaura.utils.RotationUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class RotationManager {
    private static final Minecraft mc = Minecraft.getInstance();
    
    public static int rotationMode = 0; // 0=FunTime, 1=Snap, 2=Grim, 3=Vulcan, 4=Legit
    
    private static final IRotation FUN_TIME = new FunTimeRotation();
    private static final IRotation SNAP = new SnapRotation();
    private static final IRotation GRIM = new GrimRotation();
    private static final IRotation VULCAN = new VulcanRotation();
    private static final IRotation LEGIT = new LegitRotation();

    public static void updateRotation(LivingEntity target) {
        if (target == null) return;

        Vec3 eyePos = mc.player.getEyePosition();
        Vec3 aimPoint = MultipointManager.getAimPoint(target);

        float[] targetAngles = RotationUtils.calculateAngles(eyePos, aimPoint);
        float targetYaw = targetAngles[0];
        float targetPitch = Math.max(-89f, Math.min(89f, targetAngles[1]));

        IRotation rotation = switch (rotationMode) {
            case 1 -> SNAP;
            case 2 -> GRIM;
            case 3 -> VULCAN;
            case 4 -> LEGIT;
            default -> FUN_TIME;
        };

        float[] finalAngles = rotation.calculate(targetYaw, targetPitch, mc.player.getYRot(), mc.player.getXRot());
        
        // ВАЖНО: Меняем ТОЛЬКО тело, камера (FreeLook) остается на месте
        mc.player.setYRot(finalAngles[0]);
        mc.player.setXRot(finalAngles[1]);
    }
}
