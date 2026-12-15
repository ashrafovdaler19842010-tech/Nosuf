package com.example.client.pvp;

import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

public class EspRenderer {
    public static boolean enabled = false;

    public static void register() {
        LevelRenderEvents.BEFORE_GIZMOS.register(context -> {
            if (!enabled) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) return;

            for (Player p : mc.level.players()) {
                if (p == mc.player) continue;
                boolean friend = FriendManager.isFriend(p.getName().getString());

                if (friend) {
                    AABB box = p.getBoundingBox();
                    // GizmoStyle.stroke(color) — только контур; strokeAndFill — с заливкой
                    GizmoStyle style = GizmoStyle.stroke(0xFF00FF00); // зелёный контур
                    Gizmos.cuboid(box, style).setAlwaysOnTop();
                }
            }
        });
    }
}
