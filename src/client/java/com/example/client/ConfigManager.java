package com.example.client;

import com.example.client.modules.AimBot;
import com.example.client.modules.ConditionChecker;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;

public class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final File CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("nosuf.json").toFile();

    public static void load() {
        if (!CONFIG_FILE.exists()) return;
        try (FileReader reader = new FileReader(CONFIG_FILE)) {
            ConfigData data = GSON.fromJson(reader, ConfigData.class);
            if (data != null) {
                // TriggerBot
                ConditionChecker.enabled = data.enabled;
                ConditionChecker.onlyCrits = data.onlyCrits;
                ConditionChecker.onlySword = data.onlySword;
                ConditionChecker.sprintReset = data.sprintReset;
                ConditionChecker.waterAttack = data.waterAttack;
                ConditionChecker.ignoreFriends = data.ignoreFriends;
                ConditionChecker.minCooldown = data.minCooldown;
                ConditionChecker.maxCooldown = data.maxCooldown;

                // AimBot
                AimBot.enabled = data.aimEnabled;
                AimBot.range = data.aimRange;
                AimBot.fov = data.aimFov;
                AimBot.onlySword = data.aimOnlySword;
                AimBot.onlyX = data.aimOnlyX;
                AimBot.smooth = data.aimSmooth;
                AimBot.speed = data.aimSpeed;
                AimBot.aimHeight = data.aimHeight;
                AimBot.beforeHitbox = data.aimBeforeHitbox;
                AimBot.useInOut = data.aimUseInOut;
                AimBot.inBoost = data.aimInBoost;
                AimBot.outDamp = data.aimOutDamp;
            }
        } catch (Exception e) {
            // Тихо игнорируем
        }
    }

    public static void save() {
        try {
            ConfigData data = new ConfigData();
            // TriggerBot
            data.enabled = ConditionChecker.enabled;
            data.onlyCrits = ConditionChecker.onlyCrits;
            data.onlySword = ConditionChecker.onlySword;
            data.sprintReset = ConditionChecker.sprintReset;
            data.waterAttack = ConditionChecker.waterAttack;
            data.ignoreFriends = ConditionChecker.ignoreFriends;
            data.minCooldown = ConditionChecker.minCooldown;
            data.maxCooldown = ConditionChecker.maxCooldown;

            // AimBot
            data.aimEnabled = AimBot.enabled;
            data.aimRange = AimBot.range;
            data.aimFov = AimBot.fov;
            data.aimOnlySword = AimBot.onlySword;
            data.aimOnlyX = AimBot.onlyX;
            data.aimSmooth = AimBot.smooth;
            data.aimSpeed = AimBot.speed;
            data.aimHeight = AimBot.aimHeight;
            data.aimBeforeHitbox = AimBot.beforeHitbox;
            data.aimUseInOut = AimBot.useInOut;
            data.aimInBoost = AimBot.inBoost;
            data.aimOutDamp = AimBot.outDamp;

            if (!CONFIG_FILE.getParentFile().exists()) CONFIG_FILE.getParentFile().mkdirs();
            try (FileWriter writer = new FileWriter(CONFIG_FILE)) {
                GSON.toJson(data, writer);
            }
        } catch (Exception e) {
            // Тихо игнорируем
        }
    }

    private static class ConfigData {
        boolean enabled = false;
        boolean onlyCrits = true;
        boolean onlySword = true;
        boolean sprintReset = true;
        boolean waterAttack = true;
        boolean ignoreFriends = true;
        int minCooldown = 70;
        int maxCooldown = 85;

        boolean aimEnabled = false;
        double aimRange = 4.0;
        double aimFov = 90.0;
        boolean aimOnlySword = true;
        boolean aimOnlyX = false;
        boolean aimSmooth = true;
        double aimSpeed = 0.35;
        double aimHeight = 0.85;
        boolean aimBeforeHitbox = true;
        boolean aimUseInOut = true;
        double aimInBoost = 1.8;
        double aimOutDamp = 0.55;
    }
}
