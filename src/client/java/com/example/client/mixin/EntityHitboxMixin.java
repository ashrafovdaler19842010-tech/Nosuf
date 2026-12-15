package com.example.client.mixin;

import com.example.client.pvp.AimHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityHitboxMixin {

    @Inject(method = "getBoundingBox", at = @At("RETURN"), cancellable = true)
    private void onGetBoundingBox(CallbackInfoReturnable<AABB> cir) {
        if (!AimHelper.enabled) return;

        Entity self = (Entity) (Object) this;
        if (!(self instanceof Player)) return;

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || self == mc.player) return;

        if (AimHelper.swordOnly) {
            ItemStack held = mc.player.getMainHandItem();
            boolean isSword = held.is(Items.WOODEN_SWORD)
                    || held.is(Items.STONE_SWORD)
                    || held.is(Items.IRON_SWORD)
                    || held.is(Items.GOLDEN_SWORD)
                    || held.is(Items.DIAMOND_SWORD)
                    || held.is(Items.NETHERITE_SWORD);
            if (!isSword) return;
        }

        double distSq = mc.player.distanceToSqr(self);
        if (distSq > AimHelper.range * AimHelper.range) return;

        AABB original = cir.getReturnValue();
        AimHelper.rememberOriginalBox(self, original);

        double f = AimHelper.expandFactor - 1.0; // 1.4 -> 0.4
        double expandX = original.getXsize() * f * 0.5;
        double expandZ = original.getZsize() * f * 0.5;
        cir.setReturnValue(original.inflate(expandX, 0.0, expandZ));
    }
}
