package com.example.client.killaura;

import com.example.client.FriendSyncManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

public class TargetManager {
    private static final Minecraft mc = Minecraft.getInstance();
    public static LivingEntity target = null;

    public static float aimRange = 6.0f;

    public static void update() {
        List<Player> targets = mc.level.players().stream()
                .filter(p -> p != mc.player && p.isAlive())
                .filter(p -> !FriendSyncManager.isFriend(p.getName().getString()))
                .filter(p -> mc.player.distanceTo(p) <= aimRange)
                .sorted(Comparator.comparingDouble(p -> mc.player.distanceTo(p)))
                .collect(Collectors.toList());
        
        target = targets.isEmpty() ? null : targets.get(0);
    }
}
