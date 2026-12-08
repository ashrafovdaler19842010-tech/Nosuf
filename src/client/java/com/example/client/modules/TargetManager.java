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
            // Удерживаем цель на расстоянии 4 блоков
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

    // Ближайшая точка, но ограниченная по высоте (грудь-шея), чтобы не дергалась голова
    public static Vec3 getClosestHitboxPoint(LivingEntity target, Vec3 eyesPos) {
        AABB box = target.getBoundingBox();
        double x = Math.max(box.minX, Math.min(eyesPos.x, box.maxX));
        double z = Math.max(box.minZ, Math.min(eyesPos.z, box.maxZ));
        
        // Ограничиваем высоту: от середины хитбокса (грудь) до верха (шея)
        double minY = box.minY + (box.maxY - box.minY) * 0.5; // Грудь
        double maxY = box.maxY - 0.1; // Шея
        double y = Math.max(minY, Math.min(eyesPos.y, maxY));
        
        return new Vec3(x, y, z);
    }
}
