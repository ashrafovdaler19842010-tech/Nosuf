package com.example.client.mixin;

import com.example.client.ClickGuiScreen;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderer.class)
public class EntityRendererMixin {

    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void removeGlow(CallbackInfoReturnable<RenderType> cir) {
        if (ClickGuiScreen.isModuleEnabled("NoRender")) {
            // Отключаем слой обводки (свечение)
            cir.setReturnValue(null);
        }
    }
}
