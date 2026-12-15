package com.example.client.pvp;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Matrix4f;

import java.lang.reflect.Method;

public class EspRenderer {
    public static boolean enabled = false;

    public static void register() {
        LevelRenderEvents.END_MAIN.register(context -> {
            if (!enabled) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) return;

            PoseStack matrices = invokePoseStack(context);
            Object bufferSource = invokeBufferSource(context);
            if (matrices == null || bufferSource == null) return;

            Method getBuffer = findGetBuffer(bufferSource.getClass());
            if (getBuffer == null) return;

            Camera camera = getCamera(mc);
            if (camera == null) return;

            VertexConsumer lineVc = invokeBuffer(getBuffer, bufferSource, RenderTypes.lines());
            VertexConsumer fillVc = invokeBuffer(getBuffer, bufferSource, RenderTypes.debugFilledBox());
            if (lineVc == null || fillVc == null) return;

            for (Player p : mc.level.players()) {
                if (p == mc.player) continue;
                boolean friend = FriendManager.isFriend(p.getName().getString());

                if (friend) {
                    AABB box = p.getBoundingBox();
                    drawLineBox(matrices, lineVc, box, 0f, 1f, 0f, 1f);
                    drawFilledBox(matrices, fillVc, box, 0f, 1f, 0f, 0.2f);

                    Vec3 top = p.position().add(0, p.getBbHeight() + 0.3, 0);
                    AABB marker = new AABB(
                            top.x - 0.1, top.y, top.z - 0.1,
                            top.x + 0.1, top.y + 0.2, top.z + 0.1
                    );
                    drawLineBox(matrices, lineVc, marker, 0f, 1f, 0f, 1f);
                }
            }

            invokeEndBatch(bufferSource);
        });
    }

    private static void drawLineBox(PoseStack matrices, VertexConsumer vc, AABB box,
                                    float r, float g, float b, float a) {
        VoxelShape shape = Shapes.create(box);
        int color = ((int) (a * 255) << 24) | ((int) (r * 255) << 16)
                | ((int) (g * 255) << 8) | (int) (b * 255);
        ShapeRenderer.renderShape(matrices, vc, shape, 0, 0, 0, color, 1.0f);
    }

    private static void drawFilledBox(PoseStack matrices, VertexConsumer vc,
                                      AABB box, float r, float g, float b, float a) {
        ShapeRenderer.addChainedFilledBoxVertices(
                matrices, vc,
                (float) box.minX, (float) box.minY, (float) box.minZ,
                (float) box.maxX, (float) box.maxY, (float) box.maxZ,
                r, g, b, a
        );
    }

    // ====== безопасные вызовы рендер-контекста (26.3) ======

    private static PoseStack invokePoseStack(Object ctx) {
        for (String name : new String[]{"poseStack", "matrixStack", "getPoseStack", "getMatrixStack"}) {
            try {
                Method m = ctx.getClass().getMethod(name);
                Object r = m.invoke(ctx);
                if (r instanceof PoseStack ps) return ps;
            } catch (Exception ignored) {}
        }
        return null;
    }

    private static Object invokeBufferSource(Object ctx) {
        for (String name : new String[]{"bufferSource", "consumers", "getBufferSource", "getConsumers", "vertexConsumers"}) {
            try {
                Method m = ctx.getClass().getMethod(name);
                Object r = m.invoke(ctx);
                if (r != null) return r;
            } catch (Exception ignored) {}
        }
        return null;
    }

    private static Method findGetBuffer(Class<?> clazz) {
        for (Method m : clazz.getMethods()) {
            if (m.getName().equals("getBuffer") && m.getParameterCount() == 1) return m;
        }
        return null;
    }

    private static VertexConsumer invokeBuffer(Method getBuffer, Object bufferSource, Object renderType) {
        try {
            Object vc = getBuffer.invoke(bufferSource, renderType);
            if (vc instanceof VertexConsumer consumer) return consumer;
        } catch (Exception ignored) {}
        return null;
    }

    private static void invokeEndBatch(Object bufferSource) {
        try {
            Method m = bufferSource.getClass().getMethod("endBatch");
            m.invoke(bufferSource);
        } catch (Exception ignored) {}
    }

    private static Camera getCamera(Minecraft mc) {
        for (String name : new String[]{"getMainCamera", "getCamera"}) {
            try {
                Method m = mc.gameRenderer.getClass().getMethod(name);
                Object r = m.invoke(mc.gameRenderer);
                if (r instanceof Camera cam) return cam;
            } catch (Exception ignored) {}
        }
        return null;
    }

    // ====== текст и броня (без изменений) ======

    private static String buildEspText(Player p, boolean friend) {
        String name = p.getName().getString();
        String display = p.getDisplayName().getString();
        String prefix = "";
        int idx = display.indexOf(']');
        if (display.startsWith("[") && idx > 0) {
            prefix = display.substring(0, idx + 1) + " ";
        }

        String inv = p.isInvisible() ? " §5[INV]" : "";
        int hp = p.isInvisible() ? 999 : (int) Math.ceil(p.getHealth());

        return (friend ? "§a" : "§f") + prefix + name + " §c" + hp + "hp" + inv + " §r" + armorIcons(p);
    }

    private static String armorIcons(Player p) {
        return icon(p.getItemBySlot(EquipmentSlot.HEAD), "H")
             + icon(p.getItemBySlot(EquipmentSlot.CHEST), "C")
             + icon(p.getItemBySlot(EquipmentSlot.LEGS), "L")
             + icon(p.getItemBySlot(EquipmentSlot.FEET), "B");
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
