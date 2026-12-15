package com.example.client.mixin;

import com.example.client.pvp.AimHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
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

        double distSq = mc.player.distanceToSqr(self);
        if (distSq > AimHelper.range * AimHelper.range) return;

        AABB bb = cir.getReturnValue();
        double expandX = bb.getXsize() / 2.0;
        double expandZ = bb.getZsize() / 2.0;
        cir.setReturnValue(bb.inflate(expandX, 0.0, expandZ));
    }
}
