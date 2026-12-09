package com.example.client.modules;

import com.example.client.config.AuraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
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
            // Удержание цели в радиусе НАВОДКИ (4 блока)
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

    // Ближайшая точка на хитбоксе (closest angle) с приоритетом центра (грудь/шея)
    public static Vec3 getClosestHitboxPoint(LivingEntity target, Vec3 eyesPos) {
        AABB box = target.getBoundingBox();
        
        // Центр по X/Z
        double centerX = (box.minX + box.maxX) / 2.0;
        double centerZ = (box.minZ + box.maxZ) / 2.0;
        // Высота: уровень груди/шеи (70% от низа к верху)
        double targetY = box.minY + (box.maxY - box.minY) * 0.7;
        
        // Смешиваем центр и ближайшую точку к глазам (80% центр, 20% ближайшая)
        double closestX = Math.max(box.minX, Math.min(eyesPos.x, box.maxX));
        double closestZ = Math.max(box.minZ, Math.min(eyesPos.z, box.maxZ));
        
        double finalX = centerX * 0.8 + closestX * 0.2;
        double finalZ = centerZ * 0.8 + closestZ * 0.2;
        
        return new Vec3(finalX, targetY, finalZ);
    }
}
