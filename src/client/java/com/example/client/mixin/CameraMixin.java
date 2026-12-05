package com.example.client.mixin;

import com.example.client.KillAuraModule;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "update", at = @At("TAIL"))
    public void update(CallbackInfo ci) {
        if (KillAuraModule.freeLookEnabled) {
            // Подменяем углы ванильной камеры на наши свободные
            this.setRotation(KillAuraModule.freeLookYaw, KillAuraModule.freeLookPitch);
        }
    }
}
