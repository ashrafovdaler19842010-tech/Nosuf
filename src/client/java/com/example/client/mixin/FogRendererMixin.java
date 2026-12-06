package com.example.client.mixin;

import com.example.client.ClickGuiScreen;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker; // Замена RenderTickCounter
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.fog.FogRenderer; // Актуальный путь
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public class FogRendererMixin {

    @Inject(method = "applyFog", at = @At("HEAD"), cancellable = true)
    private void removeFog(Camera camera, int viewDistance, boolean thick, DeltaTracker deltaTracker, float skyDarkness, ClientLevel world, CallbackInfoReturnable<Vector4f> cir) {
        if (ClickGuiScreen.isModuleEnabled("NoRender")) {
            // Возвращаем прозрачный туман (RGBA = 0,0,0,0)
            cir.setReturnValue(new Vector4f(0, 0, 0, 0));
        }
    }
}
