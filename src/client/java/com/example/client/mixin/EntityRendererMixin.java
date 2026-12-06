package com.example.client.mixin;

import com.example.client.ClickGuiScreen;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType; // Новый пакет!
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class EntityRendererMixin<T extends LivingEntity, S extends LivingEntityRenderState, M extends EntityModel<? super S>> {

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void removeGlow(T entity, boolean visible, boolean translucent, boolean showOutline, CallbackInfoReturnable<RenderType> cir) {
        if (ClickGuiScreen.isModuleEnabled("NoRender") && showOutline) {
            // Если нужно убрать свечение, возвращаем null
            cir.setReturnValue(null);
        }
    }
}
