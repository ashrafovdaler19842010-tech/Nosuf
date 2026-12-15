package com.example.client.pvp;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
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
        LevelRenderEvents.END_MAIN.register(EspRenderer::onRender);
    }

    private static void onRender(LevelRenderContext context) {
        if (!enabled) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        PoseStack matrices = context.poseStack();
        MultiBufferSource.BufferSource buffers = context.bufferSource();
        Camera camera = mc.gameRenderer.getMainCamera();

        for (Player p : mc.level.players()) {
            if (p == mc.player) continue;
            boolean friend = FriendManager.isFriend(p.getName().getString());

            if (friend) {
                AABB box = p.getBoundingBox();
                LevelRenderer.renderLineBox(matrices, buffers.getBuffer(RenderTypes.lines()), box, 0f, 1f, 0f, 1f);
                drawFilledBox(matrices, buffers.getBuffer(RenderTypes.debugFilledBox()), box, 0f, 1f, 0f, 0.2f);
            }

            String text = buildEspText(p, friend);
            Vec3 pos = p.position().add(0, p.getBbHeight() + 0.5, 0);

            matrices.pushPose();
            Vec3 camPos = camera.getPos();
            matrices.translate(pos.x - camPos.x, pos.y - camPos.y, pos.z - camPos.z);
            Quaternionf rot = camera.getRotation();
            matrices.mulPose(new Matrix4f().rotation(rot));
            matrices.scale(-0.025f, -0.025f, 0.025f);

            mc.font.drawInBatch(text, -mc.font.width(text) / 2f, 0, 0xFFFFFF,
                    false, matrices.last().pose(), buffers,
                    net.minecraft.client.gui.Font.DisplayMode.SEE_THROUGH, 0, 0xF000F0);
            matrices.popPose();
        }

        buffers.endBatch();
    }

    // drawFilledBox / quad / buildEspText / armorIcons 保持不变，但 armorIcons 改用 getArmorStack
    private static String armorIcons(Player p) {
        return icon(p.getInventory().getArmorStack(3), "H")
             + icon(p.getInventory().getArmorStack(2), "C")
             + icon(p.getInventory().getArmorStack(1), "L")
             + icon(p.getInventory().getArmorStack(0), "B");
    }
}
