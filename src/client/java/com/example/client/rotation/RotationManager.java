package com.example.client.rotation;

import com.example.client.config.AuraConfig;
import com.example.client.modules.TargetManager;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class RotationManager {
    
    // Текущие целевые углы
    private static float targetYaw = 0f;
    private static float targetPitch = 0f;

    // Состояние для задержки реакции
    private static long lastTargetChangeTime = 0;
    private static LivingEntity lastTarget = null;

    public static void updateRotation() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        LivingEntity target = TargetManager.getCurrentTarget();
        
        // Если цели нет или аура выключена, ничего не делаем
        if (target == null || !AuraConfig.enabled) {
            return;
        }

        // --- 1. ЗАДЕРЖКА РЕАКЦИИ ---
        // Если цель только что сменилась, ждём ~100мс перед началом доводки
        if (target != lastTarget) {
            lastTarget = target;
            lastTargetChangeTime = System.currentTimeMillis();
            return; // Пропускаем тик, ждём
        }
        
        if (System.currentTimeMillis() - lastTargetChangeTime < 100) {
            return; // Всё ещё ждём реакцию
        }

        // --- 2. ВЫЧИСЛЕНИЕ УГЛОВ ---
        Vec3 eyePos = mc.player.getEyePosition(1.0f);
        // Получаем ближайшую точку хитбокса с мини-рандомизацией (из TargetManager)
        Vec3 targetPos = TargetManager.getClosestHitboxPoint(target, eyePos);

        double dx = targetPos.x - eyePos.x;
        double dy = targetPos.y - eyePos.y;
        double dz = targetPos.z - eyePos.z;
        double dist = Math.sqrt(dx * dx + dz * dz);

        // Идеальные углы на цель
        float idealYaw = (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0F);
        float idealPitch = (float) (-Math.toDegrees(Math.atan2(dy, dist)));

        // --- 3. ПЛАВНАЯ ДОВОДКА (Интерполяция) ---
        // Разница между текущим углом и идеальным
        float yawDiff = Mth.wrapDegrees(idealYaw - mc.player.getYRot());
        float pitchDiff = Mth.wrapDegrees(idealPitch - mc.player.getXRot());

        // Скорость поворота (настраивается в конфиге, по умолчанию быстро, но не снэп)
        // 1.0f = полный поворот за тик (снэп), 0.5f = половинный поворот за тик
        float speed = 0.65f; 
        
        float newYaw = mc.player.getYRot() + (yawDiff * speed);
        float newPitch = mc.player.getXRot() + (pitchDiff * speed);

        // --- 4. GCD-ФИКС (Обход FunTime/Grim) ---
        // Округляем углы до шага, кратного 0.15 градуса
        float sensitivity = 0.5f; // Можно вынести в конфиг
        float f = sensitivity * 0.6f + 0.2f;
        float gcd = f * f * f * 8.0f * 0.15f;
        
        newYaw = Math.round(newYaw / gcd) * gcd;
        newPitch = Math.round(newPitch / gcd) * gcd;

        // --- 5. МИКРО-ШУМ (Jitter) ---
        // Добавляем случайное дрожание, чтобы прицел не залипал идеально
        if (AuraConfig.noiseStrength > 0) {
            float jitterYaw = (float) ((Math.random() - 0.5) * AuraConfig.noiseStrength);
            float jitterPitch = (float) ((Math.random() - 0.5) * AuraConfig.noiseStrength);
            newYaw += jitterYaw;
            newPitch += jitterPitch;
        }

        // Ограничиваем Pitch, чтобы не сломать шею
        newPitch = Mth.clamp(newPitch, -90.0f, 90.0f);

        // --- 6. ПРИМЕНЕНИЕ РОТАЦИИ ---
        // ВАЖНО: Мы меняем реальный угол игрока (getYRot / getXRot).
        // Сервер и другие игроки увидят этот поворот.
        mc.player.setYRot(newYaw);
        mc.player.setXRot(newPitch);
        
        // Синхронизация тела (чтобы модель не отставала от головы)
        mc.player.yBodyRot = newYaw;
        mc.player.yHeadRot = newYaw;
    }

    // Сброс состояния при выключении
    public static void reset() {
        lastTarget = null;
        lastTargetChangeTime = 0;
    }
}
