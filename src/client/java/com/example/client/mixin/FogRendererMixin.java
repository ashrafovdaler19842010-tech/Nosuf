package com.example.client.mixin;

import com.example.client.ClickGuiScreen;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker; // Верный тип для 26.3
import net.minecraft.client.multiplayer.ClientLevel; // Верный тип для 26.3
import net.minecraft.client.renderer.fog.FogRenderer;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(FogRenderer.class)
public class FogRendererMixin {

    // В 26.3 актуальный метод для управления туманом — setupFog.
    // Его сигнатура подтверждена официальными маппингами и рабочими модами.
    @Inject(method = "setupFog", at = @At("HEAD"), cancellable = true)
    private void removeFog(Camera camera, int viewDistance, boolean thick, DeltaTracker deltaTracker, float skyDarkness, ClientLevel world, CallbackInfoReturnable<Vector4f> cir) {
        if (ClickGuiScreen.isModuleEnabled("NoRender")) {
            // Возвращаем полностью прозрачный туман (RGBA = 0,0,0,0)
            cir.setReturnValue(new Vector4f(0, 0, 0, 0));
        }
    }
}
