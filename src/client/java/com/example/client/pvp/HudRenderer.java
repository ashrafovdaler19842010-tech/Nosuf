package com.example.client.pvp;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;

public class HudRenderer {

    public static void register() {
        // В 26.3 HudRenderCallback deprecated, используем HudElementRegistry
        HudElementRegistry.attachElementBefore(
                Identifier.fromNamespaceAndPath("nosuf", "friend_compass"),
                HudRenderer::render
        );
    }

    private static void render(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        if (!EspRenderer.enabled) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        Player nearest = null;
        double best = Double.MAX_VALUE;
        for (Player p : mc.level.players()) {
            if (p == mc.player) continue;
            if (!FriendManager.isFriend(p.getName().getString())) continue;
            double d = mc.player.distanceToSqr(p);
            if (d < best) {
                best = d;
                nearest = p;
            }
        }
        if (nearest == null) return;

        float yawTo = yawTo(mc.player, nearest);
        float diff = wrapDegrees(yawTo - mc.player.getYRot());
        String arrow = arrowFor(diff);
        int dist = (int) Math.sqrt(best);

        int screenW = mc.getWindow().getGuiScaledWidth();
        int x = screenW - 80;
        int y = 10;

        graphics.fill(x - 4, y - 4, x + 56, y + 14, 0x66000000);
        graphics.drawString(mc.font, arrow + " " + dist + "m", x, y, 0x00FF00, true);
    }

    private static float yawTo(Player from, Player to) {
        double dx = to.getX() - from.getX();
        double dz = to.getZ() - from.getZ();
        return (float) Math.toDegrees(Math.atan2(-dx, dz));
    }

    private static float wrapDegrees(float angle) {
        angle %= 360f;
        if (angle >= 180f) angle -= 360f;
        if (angle < -180f) angle += 360f;
        return angle;
    }

    private static String arrowFor(float diff) {
        if (diff > -22.5f && diff <= 22.5f) return "↑";
        if (diff > 22.5f && diff <= 67.5f) return "↗";
        if (diff > 67.5f && diff <= 112.5f) return "→";
        if (diff > 112.5f && diff <= 157.5f) return "↘";
        if (diff > 157.5f || diff <= -157.5f) return "↓";
        if (diff > -157.5f && diff <= -112.5f) return "↙";
        if (diff > -112.5f && diff <= -67.5f) return "←";
        return "↖";
    }
}
