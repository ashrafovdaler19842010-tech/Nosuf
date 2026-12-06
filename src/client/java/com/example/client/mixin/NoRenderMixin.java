package com.example.client.mixin;

import com.example.client.ClickGuiScreen;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker; // Замена RenderTickCounter
import net.minecraft.client.renderer.Lightmap; // Замена LightTexture
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.fog.FogRenderer; // Новый путь FogRenderer
import net.minecraft.client.renderer.rendertype.RenderType; // Новый путь RenderType
import net.minecraft.client.multiplayer.ClientLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({FogRenderer.class, Lightmap.class, EntityRenderer.class})
public class NoRenderMixin {

    // 1. Убираем туман (Fog)
    @Inject(method = "applyFog", at = @At("HEAD"), cancellable = true)
    private void removeFog(Camera camera, int viewDistance, boolean thick, DeltaTracker tickCounter, float skyDarkness, ClientLevel world, CallbackInfoReturnable<org.joml.Vector4f> cir) {
        if (ClickGuiScreen.isModuleEnabled("NoRender")) {
            cir.setReturnValue(new org.joml.Vector4f(0, 0, 0, 0)); // Прозрачный туман
        }
    }

    // 2. Убираем темноту (Darkness / Warden effect)
    @Inject(method = "updateLightTexture", at = @At("HEAD"), cancellable = true)
    private void removeDarkness(float partialTicks, CallbackInfo ci) {
        if (ClickGuiScreen.isModuleEnabled("NoRender")) {
            ci.cancel(); // Отключаем обновление текстуры света (убирает темноту)
        }
    }

    // 3. Убираем свечение (Glow / Outline)
    @Inject(method = "getRenderType", at = @At("HEAD"), cancellable = true)
    private void removeGlow(CallbackInfoReturnable<RenderType> cir) {
        if (ClickGuiScreen.isModuleEnabled("NoRender")) {
            cir.setReturnValue(null);
        }
    }
}
