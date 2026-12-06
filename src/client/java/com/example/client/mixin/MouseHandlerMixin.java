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

    @Inject(method = "turnPlayer", at = @At("HEAD"), cancellable = true)
    public void onTurnPlayer(double d, double e, CallbackInfo ci) {
        // Если Free Look включен, мы перехватываем движение мыши
        if (KillAuraModule.freeLookEnabled) {
            float f = (float) d * 0.15F;
            float g = (float) e * 0.15F;
            
            // Меняем углы свободной камеры
            KillAuraModule.freeLookYaw += f;
            KillAuraModule.freeLookPitch = Mth.clamp(KillAuraModule.freeLookPitch + g, -90.0F, 90.0F);
            
            // Отменяем поворот тела (наше тело останется смотреть туда же, куда и смотрело)
            ci.cancel();
        }
    }
}
