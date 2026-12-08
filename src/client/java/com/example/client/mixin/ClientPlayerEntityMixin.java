package com.example.client.mixin;

import com.example.client.modules.KillAuraBrain;
import com.example.client.modules.KillAuraClicker;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LocalPlayer.class)
public class ClientPlayerEntityMixin {

    // Перехватываем начало тика игрока (до отправки пакетов движения)
    @Inject(method = "tick", at = @At("HEAD"))
    private void onTick(CallbackInfo ci) {
        // 1. Мозг просчитывает ротацию и решает, можно ли бить
        KillAuraBrain.tick();
        
        // 2. Кликер моментально бьёт, если мозг разрешил
        KillAuraClicker.click();
    }
}
