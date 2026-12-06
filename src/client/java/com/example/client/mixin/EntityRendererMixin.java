package com.example.client.mixin;

import com.example.client.ClickGuiScreen;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState; // Новый обязательный импорт
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class EntityRendererMixin<T extends LivingEntity, S extends LivingEntityRenderState, M extends EntityModel<? super S>> {

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void removeGlow(S state, boolean isBodyVisible, boolean forceTransparent, boolean appearGlowing, CallbackInfoReturnable<RenderType> cir) {
        // Если модуль включен и игра пытается отрисовать свечение (appearGlowing = true)
        if (ClickGuiScreen.isModuleEnabled("NoRender") && appearGlowing) {
            // Возвращаем null, чтобы полностью отменить отрисовку обводки
            cir.setReturnValue(null);
        }
    }
}
