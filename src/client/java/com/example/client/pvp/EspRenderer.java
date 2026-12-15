package com.example.client.pvp;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

public class EspRenderer {
    public static boolean enabled = false;

    public static void register() {
        WorldRenderEvents.AFTER_ENTITIES.register(context -> {
            if (!enabled) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) return;

            PoseStack matrices = context.matrixStack();
            MultiBufferSource consumers = context.consumers();
            Camera camera = context.camera();
            if (consumers == null || matrices == null) return;

            for (Player p : mc.level.players()) {
                if (p == mc.player) continue;
                boolean friend = FriendManager.isFriend(p.getName().getString());

                if (friend) {
                    AABB box = p.getBoundingBox();
                    LevelRenderer.renderLineBox(
                            matrices,
                            consumers.getBuffer(RenderType.lines()),
                            box, 0f, 1f, 0f, 1f
                    );
                    drawFilledBox(
                            matrices,
                            consumers.getBuffer(RenderType.debugFilledBox()),
                            box, 0f, 1f, 0f, 0.2f
                    );
                }

                String text = buildEspText(p, friend);
                Vec3 pos = p.position().add(0, p.getBbHeight() + 0.5, 0);

                matrices.pushPose();
                // camera.getPos() вместо getPosition()
                Vec3 camPos = camera.getPos();
                matrices.translate(
                        pos.x - camPos.x,
                        pos.y - camPos.y,
                        pos.z - camPos.z
                );
                // В 26.3 mulPose принимает Matrix4f, а не Quaternionf
                Quaternionf rot = camera.rotation();
                matrices.mulPose(new Matrix4f().rotation(rot));
                matrices.scale(-0.025f, -0.025f, 0.025f);

                Font font = mc.font;
                int width = font.width(text);

                font.drawInBatch(
                        text,
                        -width / 2f,
                        0,
                        0xFFFFFF,
                        false,
                        matrices.last().pose(),
                        consumers,
                        Font.DisplayMode.SEE_THROUGH,
                        0,
                        0xF000F0
                );
                matrices.popPose();
            }
        });
    }

    private static void drawFilledBox(PoseStack matrices, VertexConsumer vc,
                                      AABB box, float r, float g, float b, float a) {
        Matrix4f m = matrices.last().pose();
        float minX = (float) box.minX, minY = (float) box.minY, minZ = (float) box.minZ;
        float maxX = (float) box.maxX, maxY = (float) box.maxY, maxZ = (float) box.maxZ;

        quad(vc, m, minX, minY, minZ, maxX, minY, minZ, maxX, maxY, minZ, minX, maxY, minZ, r, g, b, a);
        quad(vc, m, minX, minY, maxZ, maxX, minY, maxZ, maxX, maxY, maxZ, minX, maxY, maxZ, r, g, b, a);
        quad(vc, m, minX, minY, minZ, minX, minY, maxZ, minX, maxY, maxZ, minX, maxY, minZ, r, g, b, a);
        quad(vc, m, maxX, minY, minZ, maxX, minY, maxZ, maxX, maxY, maxZ, maxX, maxY, minZ, r, g, b, a);
        quad(vc, m, minX, minY, minZ, maxX, minY, minZ, maxX, minY, maxZ, minX, minY, maxZ, r, g, b, a);
        quad(vc, m, minX, maxY, minZ, maxX, maxY, minZ, maxX, maxY, maxZ, minX, maxY, maxZ, r, g, b, a);
    }

    private static void quad(VertexConsumer vc, Matrix4f m,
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

        String inv = p.isInvisible() ? " §5[INV]" : "";
        int hp = p.isInvisible() ? 999 : (int) Math.ceil(p.getHealth());

        return (friend ? "§a" : "§f") + prefix + name + " §c" + hp + "hp" + inv + " §r" + armorIcons(p);
    }

    private static String armorIcons(Player p) {
        // getArmorStack вместо getArmor
        return icon(p.getInventory().getArmorStack(3), "H")
             + icon(p.getInventory().getArmorStack(2), "C")
             + icon(p.getInventory().getArmorStack(1), "L")
             + icon(p.getInventory().getArmorStack(0), "B");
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
}
