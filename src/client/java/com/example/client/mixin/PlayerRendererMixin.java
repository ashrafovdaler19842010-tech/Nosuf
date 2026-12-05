package com.example.client.mixin;

import com.example.client.FriendSyncManager;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerRenderer.class)
public class PlayerRendererMixin {
    
    @Inject(method = "getArmorTexture", at = @At("HEAD"), cancellable = true)
    private void forceGreenArmorTexture(AbstractClientPlayer player, EquipmentSlot slot, CallbackInfoReturnable<Identifier> cir) {
        if (FriendSyncManager.isFriend(player.getName().getString())) {
            // Визуально надеваем зеленую кожу
            cir.setReturnValue(Identifier.withDefaultNamespace("textures/models/armor/leather_layer_1.png"));
        }
    }
}
