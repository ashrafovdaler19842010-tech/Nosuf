package com.example.client.mixin;

import com.example.client.KillAuraModule;
import net.minecraft.client.player.LocalPlayer; // <--- Исправлено здесь
import net.minecraft.world.entity.Entity;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public class EntityMixin {

    @Inject(method = "changeLookDirection", at = @At("HEAD"), cancellable = true)
    public void onLookDirection(double cursorDeltaX, double cursorDeltaY, CallbackInfo ci) {
        // Проверяем, что это именно наш игрок (LocalPlayer)
        if ((Object) this instanceof LocalPlayer) { 
            if (KillAuraModule.freeLookEnabled) {
                float f = (float) cursorDeltaX * 0.15F;
                float g = (float) cursorDeltaY * 0.15F;
                
                KillAuraModule.freeLookYaw += f;
                KillAuraModule.freeLookPitch = Mth.clamp(KillAuraModule.freeLookPitch + g, -90.0F, 90.0F);
                
                ci.cancel();
            }
        }
    }
}
