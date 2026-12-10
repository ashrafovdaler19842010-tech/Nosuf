package com.example.client.mixin;

import com.example.client.rotation.NeuroRotation;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public class ClientPlayerEntityMixin {

    // Вызов в TAIL (в конце тика), чтобы применить наш паттерн ПОСЛЕ Думика
    @Inject(method = "tick", at = @At("TAIL"))
    private void onTickTail(CallbackInfo ci) {
        NeuroRotation.updateRotation();
    }
}
