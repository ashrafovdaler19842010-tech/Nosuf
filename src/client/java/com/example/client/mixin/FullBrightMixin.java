package com.example.client.mixin;

import com.example.client.ClickGuiScreen;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Options.class)
public class FullBrightMixin {

    @Inject(method = "load", at = @At("TAIL"))
    private void onLoad(CallbackInfo ci) {
        if (ClickGuiScreen.isModuleEnabled("FullBright")) {
            Options options = (Options) (Object) this;
            // В 26.3 gamma() возвращает SimpleOption<Double>, к которому применяется .set()
            options.gamma().set(10.0D); 
        }
    }
}
