package com.example.client.rotation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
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
    private static long lastSoundTime = 0;
    private static float recordingAngleOffset = 30.0f;
    private static boolean waitingForHit = false;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File PATTERN_FILE = new File(Minecraft.getInstance().gameDirectory, "config/nosuf/aim_patterns.json");

    public static void init() { 
        try {
            loadFromFile();
        } catch (Exception e) {
            System.out.println("[Neuro] Ошибка загрузки паттернов: " + e.getMessage());
        }
    }

    public static void clearAll() { 
        patterns.clear(); 
        currentPattern = null; 
        recordingAngleOffset = 30f; 
        saveToFile(); 
    }

    public static void tick() {
        if (!isRecording) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        try {
            Player nearestPlayer = mc.level.players().stream()
                    .filter(p -> p != mc.player && p.distanceToSqr(mc.player) < 25.0)
                    .min((a, b) -> Double.compare(a.distanceToSqr(mc.player), b.distanceToSqr(mc.player)))
                    .orElse(null);

            if (nearestPlayer == null) return;

            float idealYaw = getIdealYaw(nearestPlayer);
            
            if (waitingForHit) {
                float currentDiffYaw = Mth.wrapDegrees(idealYaw - mc.player.getYRot());
                
                if (currentPattern == null) {
                    currentPattern = new AimPattern(currentDiffYaw, 0);
                } else {
                    float lastDiff = currentPattern.steps.get(currentPattern.steps.size() - 1)[0];
                    currentPattern.addStep(currentDiffYaw - lastDiff, 0);
                }

                if (mc.options.keyAttack.isDown()) {
                    if (currentPattern.steps.size() > 3) {
                        patterns.add(currentPattern);
                        saveToFile();
                        mc.player.sendSystemMessage(Component.literal("§a[Neuro] Паттерн для угла " + (int)recordingAngleOffset + "° сохранен!"));
                        playSafeSound(mc, true);
                        
                        recordingAngleOffset += 30.0f;
                        if (recordingAngleOffset > 180.0f) {
                            stopRecording();
                            mc.player.sendSystemMessage(Component.literal("§6[Neuro] Все углы (30-180) записаны!"));
                            return;
                        }
                        
                        // Безопасный поворот головы
                        mc.player.setYRot(idealYaw + recordingAngleOffset);
                        mc.player.setXRot(0);
                    }
                    currentPattern = null;
                    waitingForHit = true;
                    lastSoundTime = System.currentTimeMillis();
                }
            } else {
                if (System.currentTimeMillis() - lastSoundTime > 1000) {
                    mc.player.setYRot(idealYaw + recordingAngleOffset);
                    mc.player.setXRot(0);
                    mc.player.sendSystemMessage(Component.literal("§e[Neuro] Поверни на игрока и ударь! Угол: " + (int)recordingAngleOffset + "°"));
                    playSafeSound(mc, false);
                    waitingForHit = true;
                    lastSoundTime = System.currentTimeMillis();
                }
            }
        } catch (Exception e) {
            // Если что-то пошло не так, отключаем запись, чтобы игра не крашнулась
            stopRecording();
            if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§c[Neuro] Ошибка записи: " + e.getMessage()));
        }
    }

    public static void startRecording() {
        isRecording = true;
        recordingAngleOffset = 30.0f;
        waitingForHit = false;
        currentPattern = null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) playSafeSound(mc, true);
    }

    public static void stopRecording() {
        isRecording = false;
        waitingForHit = false;
        currentPattern = null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) playSafeSound(mc, false);
    }

    // Безопасный звук (через игрока, а не SoundManager)
    private static void playSafeSound(Minecraft mc, boolean isStart) {
        if (mc.player == null) return;
        if (isStart) {
            mc.player.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.0f, 1.0f);
        } else {
            mc.player.playSound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.5f, 0.5f);
        }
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
                    if (loaded != null) patterns = loaded;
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
}
