package com.example.client.killaura.multipoints;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.ThreadLocalRandom;

public class MultipointManager {
    public static boolean enabled = true;
    
    private static int currentPoint = 0;
    private static long lastSwitch = 0;
    private static float offsetX = 0, offsetY = 0, offsetZ = 0;

    public static Vec3 getAimPoint(Entity target) {
        if (!enabled) {
            // Если выключено, целимся строго в центр хитбокса (чтобы не смотреть в пол)
            return target.getBoundingBox().getCenter();
        }

        long now = System.currentTimeMillis();
        if (now - lastSwitch > 800) {
            currentPoint = ThreadLocalRandom.current().nextInt(3); // 0, 1, 2
            offsetX = (ThreadLocalRandom.current().nextFloat() - 0.5f) * 0.2f;
            offsetY = (ThreadLocalRandom.current().nextFloat() - 0.5f) * 0.2f;
            offsetZ = (ThreadLocalRandom.current().nextFloat() - 0.5f) * 0.2f;
            lastSwitch = now;
        }

        Vec3 base = target.position();
        float height = target.getBbHeight();
        
        // Точки: Голова, Нагрудник, Ноги (но не ниже колен)
        double yOffset = switch (currentPoint) {
            case 0 -> height * 0.85; // Голова
            case 1 -> height * 0.55; // Нагрудник
            default -> height * 0.35; // Ноги (не пол)
        };
        
        base = base.add(0, yOffset, 0);
        return base.add(offsetX, offsetY, offsetZ);
    }
}
