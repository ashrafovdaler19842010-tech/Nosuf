package com.example.client.rotation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

public class AimRecorder {
    public static boolean isRecording = false;
    public static List<AimPattern> patterns = new ArrayList<>();
    
    private static BlockPos currentCubePos = null;
    private static AimPattern currentPattern = null;
    private static float lastErrorYaw = 0;
    private static float lastErrorPitch = 0;
    private static boolean waitingForHit = false;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File PATTERN_FILE = new File(Minecraft.getInstance().gameDirectory, "config/nosuf/aim_patterns.json");

    public static void init() { loadFromFile(); }
    public static void clearAll() { patterns.clear(); saveToFile(); }

    public static void tick() {
        if (!isRecording) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;

        // Спавним настоящий блок
        if (currentCubePos == null) {
            moveCube(mc);
            waitingForHit = true;
            currentPattern = null;
        }

        if (waitingForHit) {
            Vec3 eyePos = mc.player.getEyePosition(1.0f);
            Vec3 cubePos = new Vec3(currentCubePos.getX() + 0.5, currentCubePos.getY() + 0.5, currentCubePos.getZ() + 0.5);

            float idealYaw = (float) (Math.toDegrees(Math.atan2(cubePos.z - eyePos.z, cubePos.x - eyePos.x)) - 90.0F);
            float idealPitch = (float) (-Math.toDegrees(Math.atan2(cubePos.y - eyePos.y, Math.sqrt(Math.pow(cubePos.x - eyePos.x, 2) + Math.pow(cubePos.z - eyePos.z, 2)))));

            float errorYaw = net.minecraft.util.Mth.wrapDegrees(idealYaw - mc.player.getYRot());
            float errorPitch = net.minecraft.util.Mth.wrapDegrees(idealPitch - mc.player.getXRot());

            if (currentPattern == null) {
                currentPattern = new AimPattern(errorYaw, errorPitch);
                lastErrorYaw = errorYaw;
                lastErrorPitch = errorPitch;
            } else {
                currentPattern.addStep(errorYaw - lastErrorYaw, errorPitch - lastErrorPitch);
                lastErrorYaw = errorYaw;
                lastErrorPitch = errorPitch;
            }

            // Если ударил — сохраняем паттерн и убираем блок
            if (mc.options.keyAttack.isDown()) {
                if (currentPattern.steps.size() > 3) {
                    patterns.add(currentPattern);
                    saveToFile();
                    mc.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
                }
                currentPattern = null;
                
                // Удаляем старый блок и ставим новый
                mc.level.setBlockAndUpdate(currentCubePos, Blocks.AIR.defaultBlockState());
                moveCube(mc);
            }
        }
    }

    private static void moveCube(Minecraft mc) {
        // Ставим блок на расстоянии 2.8 блоков спереди
        Vec3 spawnPos = mc.player.getEyePosition(1.0f).add(mc.player.getViewVector(1.0f).scale(2.8));
        currentCubePos = BlockPos.containing(spawnPos);
        
        // Не даем блоку заспавниться внутри стены
        if (!mc.level.getBlockState(currentCubePos).isAir()) {
            currentCubePos = BlockPos.containing(mc.player.getEyePosition().add(mc.player.getViewVector(1.0f).scale(1.5)));
        }
        
        // ИСПОЛЬЗУЕМ БЛОК КРАСНОГО КАМНЯ (его точно видно)
        mc.level.setBlockAndUpdate(currentCubePos, Blocks.REDSTONE_BLOCK.defaultBlockState());
    }

    public static void startRecording() {
        isRecording = true;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.0f, 1.0f);
    }

    public static void stopRecording() {
        isRecording = false;
        Minecraft mc = Minecraft.getInstance();
        if (currentCubePos != null && mc.level != null) {
            mc.level.setBlockAndUpdate(currentCubePos, Blocks.AIR.defaultBlockState());
            currentCubePos = null;
        }
        if (mc.player != null) mc.player.playSound(SoundEvents.NOTE_BLOCK_BASS.value(), 1.0f, 1.0f);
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
}
