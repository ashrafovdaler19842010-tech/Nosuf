package com.example.client.pvp;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;

public class PacketLogger {
    public static boolean enabled = false;
    private static long lastLogTime = 0;

    public static void onSendPacket(Object packet) {
        if (!enabled) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        String name = packet.getClass().getSimpleName();
        boolean interesting =
            packet instanceof ServerboundMovePlayerPacket
            || packet instanceof ServerboundInteractPacket
            || packet instanceof ServerboundSwingPacket;

        if (!interesting) return;

        long now = System.currentTimeMillis();
        long delta = (lastLogTime == 0) ? 0 : (now - lastLogTime);

        String line = "§7[PKT] §f+" + delta + "ms §e" + name;

        if (packet instanceof ServerboundMovePlayerPacket.Rot rot) {
            line += String.format(" §ayaw=%.1f pitch=%.1f", rot.getYRot(0), rot.getXRot(0));
        } else if (packet instanceof ServerboundMovePlayerPacket.PosRot pr) {
            line += String.format(" §ayaw=%.1f pitch=%.1f", pr.getYRot(0), pr.getXRot(0));
        }

        mc.player.sendSystemMessage(Component.literal(line));
        lastLogTime = now;
    }
}
