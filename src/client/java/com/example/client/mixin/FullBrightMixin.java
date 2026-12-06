package com.example.client.mixin;

import com.example.client.ClickGuiScreen;
import net.minecraft.client.option.GameOptions;
import net.minecraft.client.option.SimpleOption;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameOptions.class)
public class FullBrightMixin {

    @Inject(method = "load", at = @At("TAIL"))
    private void onLoad(CallbackInfo ci) {
        if (ClickGuiScreen.isModuleEnabled("FullBright")) {
            GameOptions options = (GameOptions) (Object) this;
            options.getGamma().setValue(10.0D); // Максимальная гамма
        }
    }
}
