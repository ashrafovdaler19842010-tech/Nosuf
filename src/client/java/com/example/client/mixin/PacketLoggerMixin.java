package com.example.client.mixin;

import com.example.client.pvp.PacketLogger;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Connection.class)
public class PacketLoggerMixin {

    @Inject(method = "send", at = @At("HEAD"))
    private void onSend(Packet<?> packet, CallbackInfo ci) {
        PacketLogger.onSendPacket(packet);
    }
}
