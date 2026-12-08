package com.example.client.rotation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.Minecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Player;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class AimRecorder {
    public static boolean isRecording = false;
    public static List<AimPattern> patterns = new ArrayList<>();
    
    private static AimPattern currentPattern = null;
    private static long lastAttackTime = 0;
    private static long recordStartTime = 0;
    private static final long MAX_RECORD_TIME = 10 * 60 * 1000; // 10 минут
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File PATTERN_FILE = new File(Minecraft.getInstance().gameDirectory, "config/nosuf/aim_patterns.json");

    public static void tick() {
        if (!isRecording) return;
        
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        // 10 минут лимит
        if (System.currentTimeMillis() - recordStartTime > MAX_RECORD_TIME) {
            stopRecording();
            return;
        }

        // Проверка клика ЛКМ (если кликал за последние 2 сек)
        if (mc.options.attackKey.isPressed()) {
            lastAttackTime = System.currentTimeMillis();
        }
        boolean recentlyAttacked = (System.currentTimeMillis() - lastAttackTime) < 2000;

        // Проверка игрока в 5 блоках
        Player nearestPlayer = mc.level.players().stream()
                .filter(p -> p != mc.player && p.distanceToSqr(mc.player) < 25.0)
                .min((a, b) -> Double.compare(a.distanceToSqr(mc.player), b.distanceToSqr(mc.player)))
                .orElse(null);

        if (recentlyAttacked && nearestPlayer != null) {
            float idealYaw = getIdealYaw(nearestPlayer);
            float idealPitch = getIdealPitch(nearestPlayer);
            
            float deltaYaw = mc.player.getYRot() - idealYaw;
            float deltaPitch = mc.player.getXRot() - idealPitch;

            if (currentPattern == null) {
                currentPattern = new AimPattern(deltaYaw, deltaPitch);
            }
            
            // Сохраняем только если есть реальное движение
            if (Math.abs(deltaYaw) > 0.2f || Math.abs(deltaPitch) > 0.2f) {
                currentPattern.addStep(deltaYaw, deltaPitch);
            }
        } else {
            // Если бой прервался, сохраняем паттерн
            if (currentPattern != null && currentPattern.steps.size() > 5) {
                patterns.add(currentPattern);
                saveToFile();
                if (mc.player != null) {
                    mc.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.5f, 1.5f); // Звук сохранения
                }
            }
            currentPattern = null;
        }
    }

    public static void startRecording() {
        isRecording = true;
        recordStartTime = System.currentTimeMillis();
        currentPattern = null;
        lastAttackTime = 0;
        loadFromFile(); // Подгружаем старые при старте
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 0.7f, 1.0f); // Звук старта
        }
    }

    public static void stopRecording() {
        isRecording = false;
        if (currentPattern != null && currentPattern.steps.size() > 5) {
            patterns.add(currentPattern);
            saveToFile();
        }
        currentPattern = null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.playSound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.7f, 0.5f); // Звук остановки
        }
    }

    private static void saveToFile() {
        try {
            PATTERN_FILE.getParentFile().mkdirs();
            try (FileWriter writer = new FileWriter(PATTERN_FILE)) {
                GSON.toJson(patterns, writer);
            }
        } catch (Exception ignored) {}
    }

    private static void loadFromFile() {
        try {
            if (PATTERN_FILE.exists()) {
                Type listType = new TypeToken<ArrayList<AimPattern>>(){}.getType();
                try (FileReader reader = new FileReader(PATTERN_FILE)) {
                    patterns = GSON.fromJson(reader, listType);
                }
            }
        } catch (Exception ignored) {}
    }

    private static float getIdealYaw(Player target) {
        Minecraft mc = Minecraft.getInstance();
        double dx = target.getX() - mc.player.getX();
        double dz = target.getZ() - mc.player.getZ();
        return (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0F);
    }

    private static float getIdealPitch(Player target) {
        Minecraft mc = Minecraft.getInstance();
        double dx = target.getX() - mc.player.getX();
        double dy = target.getY() - mc.player.getEyeY();
        double dz = target.getZ() - mc.player.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        return (float) (-Math.toDegrees(Math.atan2(dy, dist)));
    }
}
