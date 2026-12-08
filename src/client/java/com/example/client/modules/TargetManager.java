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
    private static int targetLockTicks = 0;

    // Главный метод: вызывается каждый тик из Brain
    public static void updateTarget() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            currentTarget = null;
            return;
        }

        // Если цель уже есть, проверяем, жива ли она и не друг ли она
        if (currentTarget != null) {
            if (!currentTarget.isAlive() || currentTarget.isRemoved() || AuraConfig.isFriend(currentTarget.getName().getString())) {
                currentTarget = null;
                targetLockTicks = 0;
            } else {
                // Держим цель, если она всё ещё в радиусе (например, 4.5 блока)
                double distSq = mc.player.distanceToSqr(currentTarget);
                if (distSq > 20.25) { // 4.5^2
                    currentTarget = null;
                    targetLockTicks = 0;
                } else {
                    targetLockTicks++;
                    return; // Цель валидна, ничего не меняем
                }
            }
        }

        // Ищем новую цель, если текущей нет
        if (currentTarget == null) {
            List<Entity> entities = mc.level.getEntities(mc.player, mc.player.getBoundingBox().inflate(4.5));
            currentTarget = entities.stream()
                    .filter(e -> e instanceof LivingEntity && e != mc.player && e.isAlive() && !e.isRemoved())
                    .map(e -> (LivingEntity) e)
                    .filter(e -> !AuraConfig.isFriend(e.getName().getString()))
                    .min(Comparator.comparingDouble(mc.player::distanceToSqr))
                    .orElse(null);
            
            if (currentTarget != null) {
                targetLockTicks = 0;
            }
        }
    }

    public static LivingEntity getCurrentTarget() {
        return currentTarget;
    }

    public static void reset() {
        currentTarget = null;
        targetLockTicks = 0;
    }

    // Вспомогательный метод для получения ближайшей точки к хитбоксу цели
    public static Vec3 getClosestHitboxPoint(LivingEntity target, Vec3 eyesPos) {
        AABB box = target.getBoundingBox();
        // Находим ближайшую точку на AABB к позиции глаз игрока
        double x = Math.max(box.minX, Math.min(eyesPos.x, box.maxX));
        double y = Math.max(box.minY, Math.min(eyesPos.y, box.maxY));
        double z = Math.max(box.minZ, Math.min(eyesPos.z, box.maxZ));
        
        // Добавляем мини-рандомизацию, чтобы не бить идеально в центр
        double randX = (Math.random() - 0.5) * 0.1;
        double randY = (Math.random() - 0.5) * 0.1;
        double randZ = (Math.random() - 0.5) * 0.1;
        
        return new Vec3(x + randX, y + randY, z + randZ);
    }
}
