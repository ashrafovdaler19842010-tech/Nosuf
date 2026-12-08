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
            // targetRange (4 блока) для наводки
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

    // Целимся в центр (X,Z) и на уровень груди/шеи (Y)
    public static Vec3 getClosestHitboxPoint(LivingEntity target, Vec3 eyesPos) {
        AABB box = target.getBoundingBox();
        double centerX = (box.minX + box.maxX) / 2;
        double centerZ = (box.minZ + box.maxZ) / 2;
        double targetY = box.minY + (box.maxY - box.minY) * 0.7; // Грудь
        
        // Микро-рандом, чтобы не быть идеально точным
        double randX = (Math.random() - 0.5) * 0.05;
        double randY = (Math.random() - 0.5) * 0.05;
        double randZ = (Math.random() - 0.5) * 0.05;
        
        return new Vec3(centerX + randX, targetY + randY, centerZ + randZ);
    }
}
