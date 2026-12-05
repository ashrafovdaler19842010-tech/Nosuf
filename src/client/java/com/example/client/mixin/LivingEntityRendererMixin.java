package com.example.client.mixin;

import com.example.client.FriendSyncManager;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer; // Целимся в класс из самой игры
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.jetbrains.annotations.Nullable;

// Внедряемся в HumanoidArmorLayer, как я писал выше
@Mixin(HumanoidArmorLayer.class) 
public class LivingEntityRendererMixin {

    @Inject(method = "getArmorResource", at = @At("HEAD"), cancellable = true)
    private void forceGreenArmorTexture(Entity entity, ItemStack stack, EquipmentSlot slot, @Nullable String type, CallbackInfoReturnable<Identifier> cir) {
        
        if (entity instanceof AbstractClientPlayer player && FriendSyncManager.isFriend(player.getName().getString())) {
            // Подсовываем зеленую кожу
            cir.setReturnValue(Identifier.withDefaultNamespace("textures/models/armor/leather_layer_1.png"));
        }
    }
}
