package com.example.client.mixin;

import com.example.client.ClickGuiScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class EntityRendererMixin<T extends LivingEntity> extends EntityRenderer<T> {

    protected EntityRendererMixin(net.minecraft.client.renderer.entity.EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Inject(method = "getRenderType", at = @At("RETURN"), cancellable = true)
    private void removeGlow(T entity, boolean visible, boolean translucent, boolean showOutline, CallbackInfoReturnable<RenderType> cir) {
        if (ClickGuiScreen.isModuleEnabled("NoRender") && showOutline) {
            cir.setReturnValue(null);
        }
    }
}
