package com.example.client.mixin;

import com.example.client.ClickGuiScreen;
import net.minecraft.client.Camera;
import net.minecraft.client.render.RenderTickCounter; // Верный тип вместо DeltaTracker
import net.minecraft.client.renderer.fog.FogRenderer;
import net.minecraft.client.world.ClientWorld; // Верный тип вместо ClientLevel
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public class FogRendererMixin {

    // Точная сигнатура метода applyFog для 26.3
    @Inject(method = "applyFog", at = @At("HEAD"), cancellable = true)
    private void removeFog(Camera camera, int viewDistance, boolean thick, RenderTickCounter tickCounter, float skyDarkness, ClientWorld world, CallbackInfoReturnable<Vector4f> cir) {
        if (ClickGuiScreen.isModuleEnabled("NoRender")) {
            // Возвращаем полностью прозрачный туман (RGBA = 0,0,0,0)
            cir.setReturnValue(new Vector4f(0, 0, 0, 0));
        }
    }
}
