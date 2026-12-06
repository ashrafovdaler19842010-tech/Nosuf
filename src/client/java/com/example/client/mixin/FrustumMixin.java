package com.example.client.mixin;

import com.example.client.KillAuraModule;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Frustum.class)
public class FrustumMixin {

    @Inject(method = "isVisible", at = @At("HEAD"), cancellable = true)
    public void forceRenderAll(AABB box, CallbackInfoReturnable<Boolean> cir) {
        // Если включена аура и Free Look, мы говорим игре, что ВСЁ видно (не грузятся чанки)
        if (KillAuraModule.freeLookEnabled && KillAuraModule.enabled) {
            cir.setReturnValue(true);
        }
    }
}
