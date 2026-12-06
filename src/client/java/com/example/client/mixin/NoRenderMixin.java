package com.example.client.mixin;

import com.example.client.ClickGuiScreen;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({FogRenderer.class, LightTexture.class, EntityRenderer.class})
public class NoRenderMixin {

    // Убираем туман (Fog)
    @Inject(method = "setupFog", at = @At("HEAD"), cancellable = true)
    private static void removeFog(Camera camera, FogRenderer.FogType fogType, float viewDistance, boolean thickFog, float tickDelta, CallbackInfoReturnable<FogRenderer.FogData> cir) {
        if (ClickGuiScreen.isModuleEnabled("NoRender")) {
            cir.setReturnValue(null); // Отменяем туман
        }
    }

    // Убираем темноту (Darkness / Warden effect)
    @Inject(method = "updateLightTexture", at = @At("HEAD"), cancellable = true)
    private void removeDarkness(float partialTicks, CallbackInfo ci) {
        if (ClickGuiScreen.isModuleEnabled("NoRender")) {
            ci.cancel(); // Отключаем рендер темноты
        }
    }

    // Убираем свечение (Glow / Outline)
    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void removeGlow(CallbackInfoReturnable<RenderType> cir) {
        if (ClickGuiScreen.isModuleEnabled("NoRender")) {
            cir.setReturnValue(null);
        }
    }
}
