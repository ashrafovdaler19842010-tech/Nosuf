package com.example.client.mixin;

import com.example.client.KillAuraModule;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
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
        // Применяем поворот камеры только если Аура и Free Look активны, и мы в игре
        if (KillAuraModule.freeLookEnabled && KillAuraModule.enabled && Minecraft.getInstance().gui.screen() == null) {
            this.setRotation(KillAuraModule.freeLookYaw, KillAuraModule.freeLookPitch);
        }
    }
}
