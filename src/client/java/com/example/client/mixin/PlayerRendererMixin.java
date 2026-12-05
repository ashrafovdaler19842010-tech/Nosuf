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
    
    // Перехватываем получение текстуры брони
    @Inject(method = "getArmorTexture", at = @At("HEAD"), cancellable = true)
    private void forceGreenArmorTexture(AbstractClientPlayer player, EquipmentSlot slot, CallbackInfoReturnable<Identifier> cir) {
        // Если игрок в друзьях, подменяем текстуру на стандартную зеленую кожу
        if (FriendSyncManager.isFriend(player.getName().getString())) {
            // Убираем проверку на слот, чтобы вся броня была зеленой
            cir.setReturnValue(Identifier.withDefaultNamespace("textures/models/armor/leather_layer_1.png"));
        }
    }
}
