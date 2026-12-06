package com.example.client.mixin;

import com.example.client.KillAuraModule;
import net.minecraft.client.MouseHandler;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {

    // В 26.3 метод onMove принимает: (long window, double x, double y, double deltaX, double deltaY, CallbackInfo ci)
    @Inject(method = "onMove", at = @At("HEAD"), cancellable = true)
    private void onMouseMoved(long window, double x, double y, double deltaX, double deltaY, CallbackInfo ci) {
        if (KillAuraModule.freeLookEnabled) {
            // Берем именно дельты (deltaX, deltaY), чтобы камера крутилась плавно
            float f = (float) deltaX * 0.15F;
            float g = (float) deltaY * 0.15F;
            
            KillAuraModule.freeLookYaw += f;
            KillAuraModule.freeLookPitch = Mth.clamp(KillAuraModule.freeLookPitch + g, -90.0F, 90.0F);
            
            // Отменяем поворот тела, чтобы сервер видел старое положение
            ci.cancel();
        }
    }
}
