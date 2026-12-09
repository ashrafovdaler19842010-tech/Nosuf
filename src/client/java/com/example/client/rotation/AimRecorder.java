package com.example.client.rotation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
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
    private static float recordingAngleOffset = 30.0f; // Начинаем с 30 градусов
    private static boolean waitingForHit = false;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File PATTERN_FILE = new File(Minecraft.getInstance().gameDirectory, "config/nosuf/aim_patterns.json");

    public static void init() { loadFromFile(); }
    public static void clearAll() { patterns.clear(); currentPattern = null; recordingAngleOffset = 30f; saveToFile(); }

    public static void tick() {
        if (!isRecording) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        Player nearestPlayer = mc.level.players().stream()
                .filter(p -> p != mc.player && p.distanceToSqr(mc.player) < 25.0)
                .min((a, b) -> Double.compare(a.distanceToSqr(mc.player), b.distanceToSqr(mc.player)))
                .orElse(null);

        if (nearestPlayer == null) return;

        float idealYaw = getIdealYaw(nearestPlayer);
        
        // Если мы ждем удар, и игрок начал двигать мышкой -> записываем
        if (waitingForHit) {
            float currentDiffYaw = Mth.wrapDegrees(idealYaw - mc.player.getYRot());
            
            if (currentPattern == null) {
                currentPattern = new AimPattern(currentDiffYaw, 0);
            } else {
                float lastDiff = currentPattern.steps.get(currentPattern.steps.size() - 1)[0];
                currentPattern.addStep(currentDiffYaw - lastDiff, 0);
            }

            // Если игрок ударил
            if (mc.options.keyAttack.isDown()) {
                if (currentPattern.steps.size() > 3) {
                    patterns.add(currentPattern);
                    saveToFile();
                    mc.player.sendSystemMessage(Component.literal("§a[Neuro] Паттерн для угла " + (int)recordingAngleOffset + "° сохранен!"));
                    playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.5f);
                    
                    // Переход на следующий угол
                    recordingAngleOffset += 30.0f;
                    if (recordingAngleOffset > 180.0f) {
                        stopRecording();
                        mc.player.sendSystemMessage(Component.literal("§6[Neuro] Все углы (30-180) записаны!"));
                        return;
                    }
                    // Принудительно крутим голову на новый угол
                    mc.player.setYRot(idealYaw + recordingAngleOffset);
                    mc.player.setXRot(0);
                }
                currentPattern = null;
                waitingForHit = true;
                lastSoundTime = System.currentTimeMillis();
            }
        } else {
            // Принудительно ставим голову в нужный угол для начала
            if (System.currentTimeMillis() - lastSoundTime > 1000) {
                mc.player.setYRot(idealYaw + recordingAngleOffset);
                mc.player.setXRot(0);
                mc.player.sendSystemMessage(Component.literal("§e[Neuro] Поверни на игрока и ударь! Угол: " + (int)recordingAngleOffset + "°"));
                playSound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.5f);
                waitingForHit = true;
                lastSoundTime = System.currentTimeMillis();
            }
        }
    }

    public static void startRecording() {
        isRecording = true;
        recordingAngleOffset = 30.0f;
        waitingForHit = false;
        currentPattern = null;
        playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.0f);
    }

    public static void stopRecording() {
        isRecording = false;
        waitingForHit = false;
        currentPattern = null;
        playSound(SoundEvents.NOTE_BLOCK_BASS.value(), 0.5f);
    }

    private static void playSound(net.minecraft.sounds.SoundEvent sound, float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, 1.0f));
    }

    private static void saveToFile() {
        try {
            PATTERN_FILE.getParentFile().mkdirs();
            try (FileWriter writer = new FileWriter(PATTERN_FILE)) {
                GSON.toJson(patterns, writer);
            }
        } catch (Exception e) { e.printStackTrace(); }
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
        } catch (Exception e) { e.printStackTrace(); }
    }

    private static float getIdealYaw(Player target) {
        Minecraft mc = Minecraft.getInstance();
        double dx = target.getX() - mc.player.getX();
        double dz = target.getZ() - mc.player.getZ();
        return (float) (Math.toDegrees(Math.atan2(dz, dx)) - 90.0F);
    }
}
