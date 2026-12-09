package com.example.client.rotation;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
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
    
    private static ArmorStand targetCube = null;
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

        if (targetCube == null || !targetCube.isAlive()) {
            targetCube = new ArmorStand(EntityType.ARMOR_STAND, mc.level);
            targetCube.setInvisible(true);
            targetCube.setNoGravity(true);
            targetCube.setInvulnerable(true);
            targetCube.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.RED_CONCRETE));
            moveCube(mc);
            mc.level.addFreshEntity(targetCube);
            waitingForHit = true;
            currentPattern = null;
        }

        if (waitingForHit) {
            Vec3 eyePos = mc.player.getEyePosition(1.0f);
            Vec3 cubePos = targetCube.position().add(0, 0.5, 0);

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

            if (mc.options.keyAttack.isDown()) {
                if (currentPattern.steps.size() > 3) {
                    patterns.add(currentPattern);
                    saveToFile();
                    mc.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
                }
                currentPattern = null;
                moveCube(mc);
            }
        }
    }

    private static void moveCube(Minecraft mc) {
        double angle = mc.player.getYRot() + (Math.random() * 120 - 60);
        double rad = Math.toRadians(angle);
        double x = mc.player.getX() + Math.sin(rad) * 2.8;
        double z = mc.player.getZ() - Math.cos(rad) * 2.8;
        double y = mc.player.getY() + (Math.random() * 1.5 - 0.5);
        targetCube.setPos(x, y, z);
    }

    public static void startRecording() {
        isRecording = true;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.playSound(SoundEvents.NOTE_BLOCK_PLING.value(), 1.0f, 1.0f);
    }

    public static void stopRecording() {
        isRecording = false;
        if (targetCube != null) { targetCube.remove(net.minecraft.world.entity.Entity.RemovalReason.DISCARDED); targetCube = null; }
        Minecraft mc = Minecraft.getInstance();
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
