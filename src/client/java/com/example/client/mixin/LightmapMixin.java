package com.example.client.mixin;

import com.example.client.ClickGuiScreen;
import net.minecraft.client.renderer.Lightmap;
import net.minecraft.client.renderer.state.LightmapRenderState; // Новый обязательный класс
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Lightmap.class)
public abstract class LightmapMixin {

    // В 26.3 метод updateLightTexture заменён на render(LightmapRenderState)
    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void removeDarkness(LightmapRenderState renderState, CallbackInfo ci) {
        if (ClickGuiScreen.isModuleEnabled("NoRender")) {
            // Полностью отменяем рендер текстуры света, убирая темноту
            ci.cancel(); 
        }
    }
}
