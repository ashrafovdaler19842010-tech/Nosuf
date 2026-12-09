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
    private static float lastDiffX = 0;
    private static float lastDiffY = 0;

    // Углы для обучения
    private static final float[] X_ANGLES = {45f, 90f, 135f, 180f, -45f, -90f, -135f, -180f};
    private static final float[] Y_ANGLES = {30f, 60f, 90f, -30f, -60f, -90f};
    
    private static int currentPhase = 0; // 0 = X, 1 = Y
    private static int angleIndex = 0;
    private static boolean waitingForClick = false;
    private static boolean wasClicking = false;
    private static long lastStateChange = 0;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File PATTERN_FILE = new File(Minecraft.getInstance().gameDirectory, "config/nosuf/aim_patterns.json");

    public static void init() {
        try {
            loadFromFile();
        } catch (Exception e) {
            System.out.println("[Neuro] Ошибка загрузки паттернов");
        }
    }

    public static void clearAll() {
        patterns.clear();
        currentPattern = null;
        currentPhase = 0;
        angleIndex = 0;
        waitingForClick = false;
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

            if (!waitingForClick) {
                // Настраиваем следующий угол
                if (currentPhase == 0 && angleIndex >= X_ANGLES.length) {
                    currentPhase = 1;
                    angleIndex = 0;
                    mc.player.sendSystemMessage(Component.literal("§6[Neuro] Переход к обучению по оси Y (вверх/вниз)"));
                }
                if (currentPhase == 1 && angleIndex >= Y_ANGLES.length) {
                    stopRecording();
                    mc.player.sendSystemMessage(Component.literal("§6[Neuro] Обучение завершено! Все паттерны записаны."));
                    return;
                }

                float xOffset = (currentPhase == 0) ? X_ANGLES[angleIndex] : 0;
                float yOffset = (currentPhase == 1) ? Y_ANGLES[angleIndex] : 0;

                // Принудительно поворачиваем голову
                mc.player.setYRot(idealYaw + xOffset);
                mc.player.setXRot(yOffset);

                // Инициализируем паттерн
                currentPattern = new AimPattern(xOffset, yOffset);
                lastDiffX = xOffset;
                lastDiffY = yOffset;

                waitingForClick = true;
                wasClicking = false;
                lastStateChange = System.currentTimeMillis();
                
                mc.player.sendSystemMessage(Component.literal("§e[Neuro] Наведись на игрока и ударь! Угол: X=" + (int)xOffset + " Y=" + (int)yOffset));
                playSound(mc, SoundEvents.NOTE_BLOCK_HAT.value());

            } else {
                // Ждем удар и записываем движения
                float currentDiffX = Mth.wrapDegrees(idealYaw - mc.player.getYRot());
                float currentDiffY = mc.player.getXRot() - ((currentPhase == 1) ? Y_ANGLES[angleIndex] : 0);

                if (currentPattern != null) {
                    float deltaX = currentDiffX - lastDiffX;
                    float deltaY = currentDiffY - lastDiffY;
                    
                    if (Math.abs(deltaX) > 0.01f || Math.abs(deltaY) > 0.01f) {
                        currentPattern.addStep(deltaX, deltaY);
                    }
                    lastDiffX = currentDiffX;
                    lastDiffY = currentDiffY;
                }

                // Обработка клика
                if (mc.options.keyAttack.isDown()) {
                    if (!wasClicking) {
                        wasClicking = true; // Начало клика
                    }
                } else {
                    if (wasClicking) {
                        // Клик отпущен -> сохраняем
                        wasClicking = false;
                        if (currentPattern != null && currentPattern.steps.size() > 3) {
                            patterns.add(currentPattern);
                            saveToFile();
                            playSound(mc, SoundEvents.EXPERIENCE_ORB_PICKUP);
                            mc.player.sendSystemMessage(Component.literal("§a[Neuro] Паттерн сохранен!"));
                        }
                        currentPattern = null;
                        waitingForClick = false;
                        angleIndex++;
                        lastStateChange = System.currentTimeMillis();
                    }
                }
            }
        } catch (Exception e) {
            stopRecording();
            if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§c[Neuro] Ошибка: " + e.getMessage()));
        }
    }

    public static void startRecording() {
        isRecording = true;
        currentPhase = 0;
        angleIndex = 0;
        waitingForClick = false;
        wasClicking = false;
        currentPattern = null;
        playSound(Minecraft.getInstance(), SoundEvents.NOTE_BLOCK_PLING.value());
    }

    public static void stopRecording() {
        isRecording = false;
        waitingForClick = false;
        currentPattern = null;
        playSound(Minecraft.getInstance(), SoundEvents.NOTE_BLOCK_BASS.value());
    }

    private static void playSound(Minecraft mc, net.minecraft.sounds.SoundEvent sound) {
        if (mc.player != null) {
            mc.player.playSound(sound, 1.0f, 1.0f);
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
