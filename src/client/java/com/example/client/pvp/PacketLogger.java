package com.example.client.pvp;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public class PacketLogger {
    public static boolean enabled = false;
    private static long lastLogTime = 0;

    public static void onSendPacket(Object packet) {
        if (!enabled) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        String name = packet.getClass().getSimpleName();
        String lower = name.toLowerCase();

        // Чёрный список: движение, углы, пинг, чат, инвентарь, тик
        if (lower.contains("moveplayer")
                || lower.contains("movevehicle")
                || lower.contains("keepalive")
                || lower.contains("clienttick")
                || lower.contains("chat")
                || lower.contains("command")
                || lower.contains("container")
                || lower.contains("setcarried")
                || lower.contains("playerinput")
                || lower.contains("playercommand")
                || lower.contains("custompayload")
                || lower.contains("clientinformation")
                || lower.contains("pong")
                || lower.contains("ping")
                || lower.contains("recipe")
                || lower.contains("pickitem")
                || lower.contains("changedifficulty")
                || lower.contains("resourcepack")
                || lower.contains("seenadvancements")
                || lower.contains("acceptteleportation")
                || lower.contains("teleport")
                || lower.contains("tickend")) {
            return;
        }

        long now = System.currentTimeMillis();
        long delta = (lastLogTime == 0) ? 0 : (now - lastLogTime);

        String line = "§7[PKT] §f+" + delta + "ms §e" + name;
        mc.player.sendSystemMessage(Component.literal(line));
        lastLogTime = now;
    }
}
