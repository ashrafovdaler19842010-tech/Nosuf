package com.example.client.modules;

import com.example.client.config.AuraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.Comparator;
import java.util.List;

public class TargetManager {
    private static LivingEntity currentTarget = null;

    public static void updateTarget() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        if (currentTarget != null) {
            double distSq = mc.player.distanceToSqr(currentTarget);
            if (!currentTarget.isAlive() || currentTarget.isRemoved() || distSq > AuraConfig.targetRange * AuraConfig.targetRange) {
                currentTarget = null;
            } else {
                return;
            }
        }

        if (currentTarget == null) {
            List<Entity> entities = mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(AuraConfig.targetRange));
            currentTarget = entities.stream()
                    .filter(e -> e instanceof LivingEntity && e != mc.player && e.isAlive() && !e.isRemoved())
                    .map(e -> (LivingEntity) e)
                    .filter(e -> !AuraConfig.isFriend(e.getName().getString()))
                    .min(Comparator.comparingDouble(mc.player::distanceToSqr))
                    .orElse(null);
        }
    }

    public static LivingEntity getCurrentTarget() { return currentTarget; }
    public static void reset() { currentTarget = null; }

    // CLOSEST ANGLE: Ищем ближайшую точку к глазу, но по Y не ниже груди (70% высоты)
    public static Vec3 getClosestHitboxPoint(LivingEntity target, Vec3 eyesPos) {
        AABB box = target.getBoundingBox();
        
        // Ближайшая точка к глазам
        double closestX = Math.max(box.minX, Math.min(eyesPos.x, box.maxX));
        double closestZ = Math.max(box.minZ, Math.min(eyesPos.z, box.maxZ));
        
        // Высота: берем самую близкую, но если она ниже 70% (грудь), поднимаем до груди
        double targetY = Math.max(box.minY + (box.maxY - box.minY) * 0.7, Math.min(eyesPos.y, box.maxY));
        targetY = Math.min(targetY, box.maxY - 0.1); // Не смотрим в самую макушку
        
        return new Vec3(closestX, targetY, closestZ);
    }
}
