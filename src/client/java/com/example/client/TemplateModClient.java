package com.example.client;

import com.example.client.config.PveBotConfig;
import com.example.client.pve.PveBotManager;
import com.example.client.pvp.AimHelper;
import com.example.client.pvp.PacketLogger;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class TemplateModClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (PveBotManager.isRunning) PveBotManager.tick();
            AimHelper.tick();
        });

        ClientSendMessageEvents.ALLOW_CHAT.register(message -> !handleCommand(message));
        ClientSendMessageEvents.ALLOW_COMMAND.register(command -> !handleCommand(command));

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            String text = message.getString();
            if (text.contains("Предметы успешно перевыставлены")) {
                PveBotConfig.itemsRelisted = true;
            }
        });
    }

    private static boolean handleCommand(String msg) {
        msg = msg.trim();
        if (msg.startsWith("/")) msg = msg.substring(1);
        Minecraft mc = Minecraft.getInstance();

        // === AIM ===
        if (msg.equals("aim")) {
            AimHelper.enabled = !AimHelper.enabled;
            if (mc.player != null) {
                mc.player.sendSystemMessage(Component.literal(
                    "§a[AIM] " + (AimHelper.enabled ? "ON" : "OFF")
                    + " §7(speed=" + AimHelper.speedTicks + ", range=" + AimHelper.range
                    + ", swordOnly=" + AimHelper.swordOnly + ")"));
            }
            return true;
        }
        if (msg.startsWith("aim speed ")) {
            try {
                int v = Integer.parseInt(msg.substring(10).trim());
                if (v == 0 || v == 1) {
                    AimHelper.speedTicks = v;
                    if (mc.player != null) mc.player.sendSystemMessage(
                        Component.literal("§a[AIM] speed = " + v));
                }
            } catch (NumberFormatException e) { }
            return true;
        }
        if (msg.startsWith("aim range ")) {
            try {
                double v = Double.parseDouble(msg.substring(10).trim());
                if (v > 0 && v <= 6) {
                    AimHelper.range = v;
                    if (mc.player != null) mc.player.sendSystemMessage(
                        Component.literal("§a[AIM] range = " + v));
                }
            } catch (NumberFormatException e) { }
            return true;
        }
        if (msg.startsWith("aim sword ")) {
            String arg = msg.substring(10).trim();
            if (arg.equals("on")) {
                AimHelper.swordOnly = true;
                if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§a[AIM] swordOnly = ON (меч)"));
            } else if (arg.equals("off")) {
                AimHelper.swordOnly = false;
                if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§a[AIM] swordOnly = OFF (любой предмет)"));
            }
            return true;
        }

        // === LOG ===
        if (msg.equals("log")) {
            PacketLogger.enabled = !PacketLogger.enabled;
            if (mc.player != null) mc.player.sendSystemMessage(
                Component.literal("§a[LOG] " + (PacketLogger.enabled ? "ON" : "OFF")));
            return true;
        }

        // === PVE ===
        if (msg.startsWith("sell ")) {
            try {
                PveBotConfig.sellPrice = Integer.parseInt(msg.substring(5).trim());
                if (mc.player != null) mc.player.sendSystemMessage(
                    Component.literal("§a[PVE] Цена продажи: " + PveBotConfig.sellPrice));
            } catch (NumberFormatException e) {
                if (mc.player != null) mc.player.sendSystemMessage(
                    Component.literal("§c[PVE] Неверный формат цены!"));
            }
            return true;
        }
        if (msg.equals("bot start")) {
            PveBotManager.start();
            if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§a[PVE] Бот запущен."));
            return true;
        }
        if (msg.equals("bot stop")) {
            PveBotManager.stop();
            if (mc.player != null) mc.player.sendSystemMessage(Component.literal("§c[PVE] Бот остановлен."));
            return true;
        }
        return false;
    }
}
