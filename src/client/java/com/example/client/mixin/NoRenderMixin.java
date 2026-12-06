package com.example.client.mixin;

import com.example.client.ClickGuiScreen;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.LightTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({BackgroundRenderer.class, LightTexture.class, LivingEntityRenderer.class})
public class NoRenderMixin {

    // Убираем туман
    @Inject(method = "applyFog", at = @At("HEAD"), cancellable = true)
    private static void removeFog(Camera camera, BackgroundRenderer.FogType fogType, float viewDistance, boolean thickFog, float tickDelta, CallbackInfoReturnable<BackgroundRenderer.FogData> cir) {
        if (ClickGuiScreen.isModuleEnabled("NoRender")) {
            cir.cancel();
        }
    }

    // Убираем темноту (Darkness/Warden)
    @Inject(method = "updateLightTexture", at = @At("HEAD"), cancellable = true)
    private void removeDarkness(float partialTicks, CallbackInfo ci) {
        if (ClickGuiScreen.isModuleEnabled("NoRender")) {
            // Отключаем рендер текстуры света, отвечающей за темноту
            ci.cancel();
        }
    }

    // Убираем свечение (Glow/Outline)
    @Inject(method = "getRenderLayer", at = @At("HEAD"), cancellable = true)
    private static void removeGlow(net.minecraft.client.render.entity.EntityRenderer<?> renderer, CallbackInfoReturnable<RenderLayer> cir) {
        if (ClickGuiScreen.isModuleEnabled("NoRender")) {
            cir.setReturnValue(null); // Отключаем слой рендера, отвечающий за обводку
        }
    }
}
