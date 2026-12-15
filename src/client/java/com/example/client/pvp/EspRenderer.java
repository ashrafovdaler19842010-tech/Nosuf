package com.example.client.pvp;

import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class EspRenderer {
    public static boolean enabled = false;

    public static void register() {
        // 3D ESP над игроками
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (!enabled) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) return;

            PoseStack matrices = context.matrixStack();
            MultiBufferSource consumers = context.consumers();
            Camera camera = context.camera();

            for (Player p : mc.level.players()) {
                if (p == mc.player) continue;
                boolean friend = FriendManager.isFriend(p.getName().getString());

                // Бокс друга (зелёный)
                if (friend) {
                    AABB box = p.getBoundingBox();
                    LevelRenderer.renderLineBox(matrices, consumers.getBuffer(RenderType.lines()),
                            box, 0f, 1f, 0f, 1f);
                    // Заливка
                    drawFilledBox(matrices, consumers.getBuffer(RenderType.debugFilledBox()), box, 0f, 1f, 0f, 0.25f);
                }

                // Текст над головой
                String text = buildEspText(p, friend);
                Vec3 pos = p.position().add(0, p.getBbHeight() + 0.5, 0);

                matrices.pushPose();
                matrices.translate(pos.x - camera.getPosition().x, pos.y - camera.getPosition().y, pos.z - camera.getPosition().z);
                matrices.mulPose(camera.rotation());
                matrices.scale(-0.025f, -0.025f, 0.025f);

                Font font = mc.font;
                int width = font.width(text);
                font.drawInBatch(text, -width / 2f, 0, 0xFFFFFF, false,
                        matrices.last().pose(), consumers, Font.DisplayMode.NORMAL, 0, 0xF000F0);
                matrices.popPose();
            }
        });

        // HUD: компас на друга
        HudRenderCallback.EVENT.register((guiGraphics, tickDelta) -> {
            if (!enabled) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) return;

            Player nearest = null;
            double best = Double.MAX_VALUE;
            for (Player p : mc.level.players()) {
                if (p == mc.player) continue;
                if (!FriendManager.isFriend(p.getName().getString())) continue;
                double d = mc.player.distanceToSqr(p);
                if (d < best) { best = d; nearest = p; }
            }
            if (nearest == null) return;

            float yawTo = yawTo(mc.player, nearest);
            float diff = wrapDegrees(yawTo - mc.player.getYRot());
            String arrow = arrowFor(diff);
            int dist = (int) Math.sqrt(best);

            int x = mc.getWindow().getGuiScaledWidth() - 80;
            int y = 10;

            guiGraphics.drawString(mc.font, arrow + " " + dist + "m", x, y, 0x00FF00);
        });
    }

    private static void drawFilledBox(PoseStack matrices, com.mojang.blaze3d.vertex.VertexConsumer consumer,
                                      AABB box, float r, float g, float b, float a) {
        Matrix4f m = matrices.last().pose();
        // 6 граней
        // -Z
        quad(consumer, m, box.minX, box.minY, box.minZ, box.maxX, box.minY, box.minZ,
                box.maxX, box.maxY, box.minZ, box.minX, box.maxY, box.minZ, r, g, b, a);
        // +Z
        quad(consumer, m, box.minX, box.minY, box.maxZ, box.maxX, box.minY, box.maxZ,
                box.maxX, box.maxY, box.maxZ, box.minX, box.maxY, box.maxZ, r, g, b, a);
        // -X
        quad(consumer, m, box.minX, box.minY, box.minZ, box.minX, box.minY, box.maxZ,
                box.minX, box.maxY, box.maxZ, box.minX, box.maxY, box.minZ, r, g, b, a);
        // +X
        quad(consumer, m, box.maxX, box.minY, box.minZ, box.maxX, box.minY, box.maxZ,
                box.maxX, box.maxY, box.maxZ, box.maxX, box.maxY, box.minZ, r, g, b, a);
        // -Y
        quad(consumer, m, box.minX, box.minY, box.minZ, box.maxX, box.minY, box.minZ,
                box.maxX, box.minY, box.maxZ, box.minX, box.minY, box.maxZ, r, g, b, a);
        // +Y
        quad(consumer, m, box.minX, box.maxY, box.minZ, box.maxX, box.maxY, box.minZ,
                box.maxX, box.maxY, box.maxZ, box.minX, box.maxY, box.maxZ, r, g, b, a);
    }

    private static void quad(com.mojang.blaze3d.vertex.VertexConsumer vc, Matrix4f m,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             float x3, float y3, float z3, float x4, float y4, float z4,
                             float r, float g, float b, float a) {
        vc.addVertex(m, x1, y1, z1).setColor(r, g, b, a);
        vc.addVertex(m, x2, y2, z2).setColor(r, g, b, a);
        vc.addVertex(m, x3, y3, z3).setColor(r, g, b, a);
        vc.addVertex(m, x4, y4, z4).setColor(r, g, b, a);
    }

    private static String buildEspText(Player p, boolean friend) {
        String name = p.getName().getString();
        String prefix = "";
        String display = p.getDisplayName().getString();
        int idx = display.indexOf(']');
        if (display.startsWith("[") && idx > 0) prefix = display.substring(0, idx + 1) + " ";
        String inv = p.isInvisible() ? "§5[INV]" : "";
        int hp = p.isInvisible() ? 999 : (int) Math.ceil(p.getHealth());

        String armor = armorIcons(p);

        return (friend ? "§a" : "§f") + prefix + name + " §c" + hp + "hp §6" + inv + " " + armor;
    }

    private static String armorIcons(Player p) {
        StringBuilder sb = new StringBuilder();
        sb.append(icon(p.getInventory().getArmor(3), "H"));
        sb.append(icon(p.getInventory().getArmor(2), "C"));
        sb.append(icon(p.getInventory().getArmor(1), "L"));
        sb.append(icon(p.getInventory().getArmor(0), "B"));
        return sb.toString();
    }

    private static String icon(ItemStack stack, String letter) {
        if (stack.isEmpty()) return "§8" + letter;
        if (stack.is(Items.NETHERITE_HELMET) || stack.is(Items.NETHERITE_CHESTPLATE)
                || stack.is(Items.NETHERITE_LEGGINGS) || stack.is(Items.NETHERITE_BOOTS)) return "§8" + letter;
        if (stack.is(Items.DIAMOND_HELMET) || stack.is(Items.DIAMOND_CHESTPLATE)
                || stack.is(Items.DIAMOND_LEGGINGS) || stack.is(Items.DIAMOND_BOOTS)) return "§b" + letter;
        if (stack.is(Items.IRON_HELMET) || stack.is(Items.IRON_CHESTPLATE)
                || stack.is(Items.IRON_LEGGINGS) || stack.is(Items.IRON_BOOTS)) return "§7" + letter;
        if (stack.is(Items.GOLDEN_HELMET) || stack.is(Items.GOLDEN_CHESTPLATE)
                || stack.is(Items.GOLDEN_LEGGINGS) || stack.is(Items.GOLDEN_BOOTS)) return "§6" + letter;
        return "§f" + letter;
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
