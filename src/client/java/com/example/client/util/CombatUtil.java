package com.example.client.util;

import com.example.client.config.AuraConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.ItemTags;

public class CombatUtil {
    public static boolean isHoldingSword() {
        if (!AuraConfig.onlySword) return true;
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getMainHandItem().is(ItemTags.SWORDS);
    }

    public static boolean isIndicatorReady() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        float progress = mc.player.getAttackStrengthScale(0.5f);
        return progress >= AuraConfig.attackMinIndicator && progress <= AuraConfig.attackMaxIndicator;
    }

    public static boolean isFalling() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getDeltaMovement().y < 0 && !mc.player.onGround();
    }

    public static boolean isMovingUp() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getDeltaMovement().y > 0.05;
    }

    public static boolean isRecentlyHurt() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.hurtTime > 0;
    }

    public static boolean isInWater() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && (mc.player.isInWater() || mc.player.isSwimming());
    }
}
