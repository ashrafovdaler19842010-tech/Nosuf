package com.example.client.mixin;

import com.example.client.ClickGuiScreen;
import net.minecraft.client.renderer.Lightmap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Lightmap.class)
public class LightmapMixin {

    @Inject(method = "updateLightTexture", at = @At("HEAD"), cancellable = true)
    private void removeDarkness(float partialTicks, CallbackInfo ci) {
        if (ClickGuiScreen.isModuleEnabled("NoRender")) {
            // Отменяем обновление текстуры света, убирая эффекты темноты
            ci.cancel();
        }
    }
}
