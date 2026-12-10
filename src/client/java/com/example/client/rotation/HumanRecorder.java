package com.example.client.rotation;

import com.example.client.config.AuraConfig;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class HumanRecorder {
    public static boolean isRecording = false;
    public static List<float[]> pattern = new ArrayList<>();
    
    private static float lastYaw = -999;
    private static float lastPitch = -999;
    private static int playIndex = 0;
    private static final Random random = new Random();
    
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File FILE = new File(Minecraft.getInstance().gameDirectory, "config/nosuf/human_pattern.json");

    public static void init() {
        load();
    }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        
        if (isRecording) {
            float cy = mc.player.getYRot();
            float cp = mc.player.getXRot();
            
            if (lastYaw != -999) {
                float dy = Mth.wrapDegrees(cy - lastYaw);
                float dp = cp - lastPitch;
                if (Math.abs(dy) > 0.01f || Math.abs(dp) > 0.01f) {
                    pattern.add(new float[]{dy, dp});
                }
            }
            lastYaw = cy;
            lastPitch = cp;
        }
    }

    // Этот метод вызывается ПОСЛЕ Думика в том же тике
    public static void updateRotation() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !AuraConfig.enabled || isRecording || pattern.isEmpty()) return;
        
        // Берем шаг из паттерна
        float[] step = pattern.get(playIndex);
        
        // Рандомизация силы (чтобы не было одинаково)
        float randomMult = AuraConfig.humanMultiplier * (0.9f + random.nextFloat() * 0.2f);
        
        // Прибавляем наши человеческие движения к тому, что сделал Думик
        float dy = step[0] * randomMult;
        float dp = step[1] * randomMult;
        
        float newYaw = mc.player.getYRot() + dy;
        float newPitch = Mth.clamp(mc.player.getXRot() + dp, -90.0f, 90.0f);
        
        // Применяем (перебиваем Думика на этот тик)
        mc.player.setYRot(newYaw);
        mc.player.setXRot(newPitch);
        mc.player.yBodyRot = newYaw;
        mc.player.yHeadRot = newYaw;
        
        // Ускоряем и добавляем рандомный пропуск кадров
        playIndex += AuraConfig.humanSpeed + (random.nextInt(3) - 1); // -1, 0, или +1 к скорости
        if (playIndex < 0) playIndex = 0;
        
        if (playIndex >= pattern.size()) {
            // Начинаем со случайного места, чтобы движения не повторялись
            playIndex = random.nextInt(Math.max(1, pattern.size() / 2)); 
        }
    }

    public static void startRecording() {
        isRecording = true;
        pattern.clear();
        lastYaw = -999;
        lastPitch = -999;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.sendSystemMessage(Component.literal("§a[Humanize] Запись начата. Крути мышкой 1 минуту."));
            mc.player.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.0f, 1.0f);
        }
    }

    public static void stopRecording() {
        isRecording = false;
        save();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.sendSystemMessage(Component.literal("§a[Humanize] Сохранено шагов: " + pattern.size()));
            mc.player.playSound(SoundEvents.NOTE_BLOCK_BASS.value(), 1.0f, 1.0f);
        }
    }

    private static void save() {
        try {
            FILE.getParentFile().mkdirs();
            try (FileWriter writer = new FileWriter(FILE)) {
                GSON.toJson(pattern, writer);
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    private static void load() {
        try {
            if (FILE.exists()) {
                Type type = new TypeToken<ArrayList<float[]>>(){}.getType();
                try (FileReader reader = new FileReader(FILE)) {
                    List<float[]> loaded = GSON.fromJson(reader, type);
                    if (loaded != null) pattern = loaded;
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
    }
}
