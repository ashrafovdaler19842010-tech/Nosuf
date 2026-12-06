package com.example.client.mixin;

import com.example.client.ClickGuiScreen;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({FogRenderer.class, LightTexture.class, EntityRenderer.class})
public class NoRenderMixin {

    // Убираем туман (Fog)
    @Inject(method = "applyFog", at = @At("HEAD"), cancellable = true)
    private void removeFog(Camera camera, int viewDistance, boolean thick, net.minecraft.client.renderer.RenderTickCounter tickCounter, float skyDarkness, net.minecraft.client.multiplayer.ClientLevel world, CallbackInfoReturnable<org.joml.Vector4f> cir) {
        if (ClickGuiScreen.isModuleEnabled("NoRender")) {
            cir.setReturnValue(new org.joml.Vector4f(0, 0, 0, 0)); // Прозрачный туман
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
    private void removeGlow(CallbackInfoReturnable<net.minecraft.client.renderer.RenderType> cir) {
        if (ClickGuiScreen.isModuleEnabled("NoRender")) {
            cir.setReturnValue(null);
        }
    }
}
