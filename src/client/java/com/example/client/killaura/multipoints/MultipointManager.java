package com.example.client.killaura.multipoints;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

import java.util.concurrent.ThreadLocalRandom;

public class MultipointManager {
    public static boolean enabled = true;
    
    private static float offsetX = 0, offsetY = 0, offsetZ = 0;
    private static long lastSwitch = 0;

    public static Vec3 getAimPoint(Entity target) {
        if (!enabled) {
            // Если выключено, целимся ровно в центр хитбокса (чтобы не смотреть в пол)
            return target.getBoundingBox().getCenter();
        }

        long now = System.currentTimeMillis();
        if (now - lastSwitch > 500) {
            offsetX = (ThreadLocalRandom.current().nextFloat() - 0.5f) * 0.15f;
            offsetY = (ThreadLocalRandom.current().nextFloat() - 0.5f) * 0.15f;
            offsetZ = (ThreadLocalRandom.current().nextFloat() - 0.5f) * 0.15f;
            lastSwitch = now;
        }

        Vec3 base = target.position();
        float height = target.getBbHeight();
        
        // Точка строго выше нагрудника (0.55 - 0.65 от роста), никогда в ноги
        double yOffset = height * 0.60; 
        
        base = base.add(0, yOffset, 0);
        return base.add(offsetX, offsetY, offsetZ);
    }
}
