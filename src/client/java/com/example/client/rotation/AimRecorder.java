package com.example.client.rotation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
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
    private static long lastStepTime = 0;
    private static long recordStartTime = 0;
    private static long lastSoundTime = 0;
    
    private static final long MAX_RECORD_TIME = 10 * 60 * 1000;
    private static final int TARGET_PATTERNS = 50; 
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File PATTERN_FILE = new File(Minecraft.getInstance().gameDirectory, "config/nosuf/aim_patterns.json");

    public static void init() {
        loadFromFile();
    }

    public static void tick() {
        if (!isRecording) return;
        
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        if (System.currentTimeMillis() - recordStartTime > MAX_RECORD_TIME) {
            stopRecording();
            return;
        }

        if (System.currentTimeMillis() - lastSoundTime > 10000) {
            lastSoundTime = System.currentTimeMillis();
            playSound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.5f);
            int percent = Math.min(100, (patterns.size() * 100) / TARGET_PATTERNS);
            mc.player.sendSystemMessage(Component.literal("§e[Neuro] Обучение: " + percent + "% (" + patterns.size() + "/" + TARGET_PATTERNS + ")"));
        }

        if (mc.options.keyAttack.isDown()) {
            lastAttackTime = System.currentTimeMillis();
        }
        boolean recentlyAttacked = (System.currentTimeMillis() - lastAttackTime) < 2000;

        Player nearestPlayer = mc.level.players().stream()
                .filter(p -> p != mc.player && p.distanceToSqr(mc.player) < 25.0)
                .min((a, b) -> Double.compare(a.distanceToSqr(mc.player), b.distanceToSqr(mc.player)))
                .orElse(null);

        if (recentlyAttacked && nearestPlayer != null) {
            float idealYaw = getIdealYaw(nearestPlayer);
            float idealPitch = getIdealPitch(nearestPlayer);
            
            // Записываем ОШИБКУ (расстояние от прицела до идеальной точки)
            float errorYaw = mc.player.getYRot() - idealYaw;
            float errorPitch = mc.player.getXRot() - idealPitch;

            if (currentPattern == null) {
                currentPattern = new AimPattern(errorYaw, errorPitch);
            }
            
            currentPattern.addStep(errorYaw, errorPitch);
            lastStepTime = System.currentTimeMillis();
            
        } else {
            if (currentPattern != null) {
                if (System.currentTimeMillis() - lastStepTime > 2000) {
                    // Сохраняем только если ты довел прицел до цели (ошибка в конце < 20 градусов)
                    float finalErrorYaw = currentPattern.steps.get(currentPattern.steps.size() - 1)[0];
                    if (currentPattern.steps.size() > 5 && Math.abs(finalErrorYaw) < 20.0f) {
                        patterns.add(currentPattern);
                        saveToFile();
                        playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.5f);
                        int percent = Math.min(100, (patterns.size() * 100) / TARGET_PATTERNS);
                        mc.player.sendSystemMessage(Component.literal("§a[Neuro] Паттерн сохранен! Обучение: " + percent + "%"));
                    }
                    currentPattern = null;
                }
            }
        }
    }

    public static void startRecording() {
        isRecording = true;
        recordStartTime = System.currentTimeMillis();
        lastSoundTime = System.currentTimeMillis();
        currentPattern = null;
        lastAttackTime = 0;
        playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.0f);
    }

    public static void stopRecording() {
        isRecording = false;
        if (currentPattern != null && currentPattern.steps.size() > 5) {
            float finalErrorYaw = currentPattern.steps.get(currentPattern.steps.size() - 1)[0];
            if (Math.abs(finalErrorYaw) < 20.0f) {
                patterns.add(currentPattern);
                saveToFile();
            }
        }
        currentPattern = null;
        playSound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.5f);
    }

    private static void playSound(SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, 1.0f));
    }

    private static void saveToFile() {
        try {
            PATTERN_FILE.getParentFile().mkdirs();
            try (FileWriter writer = new FileWriter(PATTERN_FILE)) {
                GSON.toJson(patterns, writer);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void loadFromFile() {
        try {
            if (PATTERN_FILE.exists()) {
                Type listType = new TypeToken<ArrayList<AimPattern>>(){}.getType();
                try (FileReader reader = new FileReader(PATTERN_FILE)) {
                    List<AimPattern> loaded = GSON.fromJson(reader, listType);
                    if (loaded != null) {
                        patterns = loaded;
                        System.out.println("[Neuro] Загружено паттернов: " + patterns.size());
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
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
