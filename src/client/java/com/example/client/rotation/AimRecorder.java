package com.example.client.rotation;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import java.util.ArrayList;
import java.util.List;

public class AimRecorder {
    public static boolean isRecording = false;
    public static List<AimPattern> recordedPatterns = new ArrayList<>();
    
    private static AimPattern currentPattern = null;
    private static long lastAttackTime = 0;
    private static long recordStartTime = 0;
    private static final long MAX_RECORD_TIME = 10 * 60 * 1000; // 10 минут

    public static void tick() {
        if (!isRecording) return;
        
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        // 1. Проверка времени (не больше 10 минут)
        if (System.currentTimeMillis() - recordStartTime > MAX_RECORD_TIME) {
            stopRecording();
            return;
        }

        // 2. Проверка: был ли клик ЛКМ за последние 2 секунды
        if (mc.options.attackKey.isPressed()) {
            lastAttackTime = System.currentTimeMillis();
        }
        boolean recentlyAttacked = (System.currentTimeMillis() - lastAttackTime) < 2000;

        // 3. Проверка: есть ли игрок в радиусе 5 блоков
        Player nearestPlayer = mc.level.players().stream()
                .filter(p -> p != mc.player && p.distanceToSqr(mc.player) < 25.0) // 5^2
                .min((a, b) -> Double.compare(a.distanceToSqr(mc.player), b.distanceToSqr(mc.player)))
                .orElse(null);

        // 4. Если условия выполнены — записываем
        if (recentlyAttacked && nearestPlayer != null) {
            // Вычисляем идеальный угол на цель
            float idealYaw = getIdealYaw(nearestPlayer);
            float idealPitch = getIdealPitch(nearestPlayer);
            
            // Разница между реальным и идеальным
            float deltaYaw = mc.player.getYRot() - idealYaw;
            float deltaPitch = mc.player.getXRot() - idealPitch;

            if (currentPattern == null) {
                currentPattern = new AimPattern(deltaYaw, deltaPitch);
            }
            
            // Сохраняем шаг (можно добавить фильтр, чтобы не писать шум, если разница слишком мала)
            if (Math.abs(deltaYaw) > 0.5f || Math.abs(deltaPitch) > 0.5f) {
                currentPattern.addStep(deltaYaw, deltaPitch);
            }
        } else {
            // Если условия пропали — завершаем паттерн и сохраняем
            if (currentPattern != null && currentPattern.steps.size() > 5) {
                recordedPatterns.add(currentPattern);
                saveToFile(); // Метод сохранения в JSON (обсудим позже)
            }
            currentPattern = null;
        }
    }

    public static void startRecording() {
        isRecording = true;
        recordStartTime = System.currentTimeMillis();
        currentPattern = null;
        lastAttackTime = 0;
    }

    public static void stopRecording() {
        isRecording = false;
        if (currentPattern != null && currentPattern.steps.size() > 5) {
            recordedPatterns.add(currentPattern);
            saveToFile();
        }
        currentPattern = null;
    }

    private static void saveToFile() {
        // Здесь будет логика записи в JSON (Gson)
        // Пока просто заглушка
        System.out.println("Сохранено паттернов: " + recordedPatterns.size());
    }

    private static float getIdealYaw(Player target) {
        double dx = target.getX() - Minecraft.getInstance().player.getX();
        double dz = target.getZ() - Minecraft.getInstance().player.getZ();
        return (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0F);
    }

    private static float getIdealPitch(Player target) {
        double dx = target.getX() - Minecraft.getInstance().player.getX();
        double dy = target.getY() - Minecraft.getInstance().player.getEyeY();
        double dz = target.getZ() - Minecraft.getInstance().player.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        return (float) (-Math.toDegrees(Math.atan2(dy, dist)));
    }
}
