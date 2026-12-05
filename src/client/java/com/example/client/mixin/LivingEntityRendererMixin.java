package com.example.client.mixin;

import com.example.client.FriendSyncManager;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public class LivingEntityRendererMixin {

    @Inject(method = "getArmorTexture", at = @At("HEAD"), cancellable = true)
    private void forceGreenArmorTexture(LivingEntity entity, EquipmentSlot slot, CallbackInfoReturnable<Identifier> cir) {
        // Проверяем, что сущность - это игрок и он находится в списке друзей
        if (entity instanceof AbstractClientPlayer player && FriendSyncManager.isFriend(player.getName().getString())) {
            // Подменяем текстуру на зеленую кожу
            cir.setReturnValue(Identifier.withDefaultNamespace("textures/models/armor/leather_layer_1.png"));
        }
    }
}
