package com.example.client.modules;

import com.example.client.config.AuraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class TargetManager {
    private static LivingEntity currentTarget = null;

    public static void updateTarget() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        if (currentTarget != null) {
            double distSq = mc.player.distanceToSqr(currentTarget);
            if (!currentTarget.isAlive() || currentTarget.isRemoved() || distSq > AuraConfig.aimRange * AuraConfig.aimRange) {
                currentTarget = null;
            } else {
                return;
            }
        }

        if (currentTarget == null) {
            List<Entity> entities = mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(AuraConfig.aimRange));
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

    // Closest Angle: Точка на хитбоксе, ближайшая к прицелу
    public static Vec3 getClosestAnglePoint(LivingEntity target, Vec3 eyesPos, float yaw, float pitch) {
        AABB box = target.getBoundingBox().inflate(0.05); // Немного расширяем хитбокс
        Vec3 center = box.getCenter();
        
        // Вектор взгляда
        double dx = -Math.sin(Math.toRadians(yaw)) * Math.cos(Math.toRadians(pitch));
        double dy = -Math.sin(Math.toRadians(pitch));
        double dz = Math.cos(Math.toRadians(yaw)) * Math.cos(Math.toRadians(pitch));
        Vec3 lookVec = new Vec3(dx, dy, dz);
        Vec3 endVec = eyesPos.add(lookVec.scale(AuraConfig.aimRange + 1.0));

        // Если мы уже смотрим на хитбокс — берем точку пересечения
        Optional<Vec3> hit = box.clip(eyesPos, endVec);
        if (hit.isPresent()) {
            return hit.get();
        }

        // Если не смотрим — находим ближайшую точку к глазам
        double x = Math.max(box.minX, Math.min(eyesPos.x, box.maxX));
        double y = Math.max(box.minY, Math.min(eyesPos.y, box.maxY));
        double z = Math.max(box.minZ, Math.min(eyesPos.z, box.maxZ));
        Vec3 closest = new Vec3(x, y, z);
        
        // Чуть-чуть тянем к центру, чтобы не залипать на углах хитбокса
        return closest.lerp(center, 0.15);
    }
}
