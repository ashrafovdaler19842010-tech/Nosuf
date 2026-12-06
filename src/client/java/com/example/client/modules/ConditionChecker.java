public static boolean isReadyToAttack() {
    if (!enabled) return false;
    if (mc.player == null || mc.level == null) return false;
    if (mc.gui.screen() != null) return false;

    // --- ЛОГИКА СБРОСА СПРИНТА ---
    if (sprintResetTicks > 0) {
        sprintResetTicks--;
        if (sprintResetTicks == 0) {
            if (shouldRestoreSprint) {
                mc.options.keyUp.setDown(true);
                shouldRestoreSprint = false;
            }
            return true;
        }
        return false;
    }

    // 1. Поиск цели
    Entity crosshair = mc.crosshairPickEntity;
    if (!(crosshair instanceof Player target)) return false;
    if (target == mc.player) return false;
    if (ignoreFriends && FriendSyncManager.isFriend(target.getName().getString())) return false;
    if (mc.player.distanceTo(target) > 3.0F) return false;

    // --- ВОДА ---
    if (mc.player.isInWater() || mc.player.isInLava()) {
        if (!waterAttack) return false;
        if (System.currentTimeMillis() - lastWaterAttack >= 750) {
            lastWaterAttack = System.currentTimeMillis();
            return true;
        }
        return false;
    }

    // 2. Только меч
    if (onlySword && !mc.player.getMainHandItem().is(ItemTags.SWORDS)) return false;

    // 3. Только криты
    if (onlyCrits) {
        if (mc.player.onGround() || mc.player.getDeltaMovement().y >= 0) return false;
    }

    // 4. Проверка индикатора атаки (Кулдаун) — ИСПРАВЛЕНО
    float cooldown = mc.player.getAttackStrengthScale(0.5F) * 100f;
    boolean fullyCharged = cooldown >= 99.5f;
    if (!fullyCharged && (cooldown < minCooldown || cooldown > maxCooldown)) return false;

    // --- СБРОС СПРИНТА ПЕРЕД УДАРОМ ---
    if (sprintReset && mc.player.isSprinting()) {
        mc.options.keyUp.setDown(false);
        shouldRestoreSprint = true;
        sprintResetTicks = 2;
        return false;
    }

    return true;
}
