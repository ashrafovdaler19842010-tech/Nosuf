package com.example.client.util;

import com.example.client.config.AuraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public class CombatUtil {
    public static boolean isHoldingSword() {
        if (!AuraConfig.onlySword) return true;
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getMainHandItem().is(ItemTags.SWORDS);
    }

    public static boolean isCritIndicatorReady() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        float progress = mc.player.getAttackStrengthScale(0.5f);
        return progress >= AuraConfig.critMinIndicator && progress <= AuraConfig.critMaxIndicator;
    }

    public static boolean isGroundIndicatorReady() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        float progress = mc.player.getAttackStrengthScale(0.5f);
        return progress >= AuraConfig.groundMinIndicator && progress <= AuraConfig.groundMaxIndicator;
    }

    public static boolean isFalling() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getDeltaMovement().y < 0 && mc.player.fallDistance > 0;
    }

    public static boolean isMovingUp() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getDeltaMovement().y > 0.05;
    }

    public static boolean isRecentlyHurt() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.hurtTime > 0;
    }

    public static boolean isTargetInRange(LivingEntity target) {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && target != null && mc.player.distanceToSqr(target) <= 3.6 * 3.6;
    }

    public static boolean isValidTarget(LivingEntity target) {
        if (!(target instanceof Player player)) return false;
        if (target == Minecraft.getInstance().player || !target.isAlive()) return false;
        return !AuraConfig.isFriend(player.getName().getString());
    }
}
