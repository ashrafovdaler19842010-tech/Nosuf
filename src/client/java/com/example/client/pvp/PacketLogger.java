package com.example.client.pvp;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundAttackPacket;
import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;

public class PacketLogger {
    public static boolean enabled = false;
    private static long lastLogTime = 0;

    public static void onSendPacket(Object packet) {
        if (!enabled) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        // Убираем Pos/Rot/PosRot из логов
        if (packet instanceof ServerboundMovePlayerPacket) return;

        boolean interesting =
            packet instanceof ServerboundAttackPacket
            || packet instanceof ServerboundPunchPacket
            || packet instanceof ServerboundInteractPacket;

        if (!interesting) return;

        String name = packet.getClass().getSimpleName();
        long now = System.currentTimeMillis();
        long delta = (lastLogTime == 0) ? 0 : (now - lastLogTime);

        String line = "§7[PKT] §f+" + delta + "ms §e" + name;
        mc.player.sendSystemMessage(Component.literal(line));
        lastLogTime = now;
    }
}
