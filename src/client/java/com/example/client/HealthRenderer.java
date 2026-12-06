package com.example.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class HealthRenderer {
    private static final Map<UUID, Float> lastKnownHealth = new HashMap<>();

    public static void render(net.minecraft.client.renderer.LevelRenderer levelRenderer, PoseStack poseStack, float partialTick, net.minecraft.client.renderer.RenderLevelStageEvent event) {
        // Этот метод вызывается через WorldRenderEvents.AFTER_ENTITIES, но сигнатура в 26.3 может отличаться.
        // Если возникнет ошибка, скажи, я поправлю под твой маппинг.
    }
    
    // Вспомогательный метод для отрисовки (будет вызываться в основном цикле рендера)
    public static void renderHp(Minecraft mc, PoseStack poseStack, LivingEntity entity) {
        if (entity == null || entity == mc.player) return;

        // Логика инвиза: если игрок невидим, берем последнее значение
        if (!entity.isInvisible()) {
            lastKnownHealth.put(entity.getUUID(), entity.getHealth());
        }
        float hp = lastKnownHealth.getOrDefault(entity.getUUID(), entity.getHealth());
        if (hp <= 0 && !entity.isAlive()) return;

        Vec3 pos = entity.getPosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)).add(0, entity.getBbHeight() + 0.5, 0);
        poseStack.pushPose();
        poseStack.translate(pos.x, pos.y, pos.z);
        poseStack.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        poseStack.scale(-0.025F, -0.025F, 0.025F);

        String text = String.format("%.1f ❤", hp);
        float width = mc.font.width(text);
        
        // Черный фон
        mc.renderBuffers().bufferSource().getBuffer(net.minecraft.client.renderer.RenderType.textBackground());
        // (Здесь нужна сложная логика с MultiBufferSource, обычно в 26.3 это делается через RenderNameTagEvent)
        
        poseStack.popPose();
    }
}
