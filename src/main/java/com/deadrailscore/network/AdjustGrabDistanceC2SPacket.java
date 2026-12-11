package com.deadrailscore.network;

import com.deadrailscore.module1_physics.GrabManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record AdjustGrabDistanceC2SPacket(double newDistance) {
    public static void encode(AdjustGrabDistanceC2SPacket msg, FriendlyByteBuf buf) {
        buf.writeDouble(msg.newDistance);
    }

    public static AdjustGrabDistanceC2SPacket decode(FriendlyByteBuf buf) {
        return new AdjustGrabDistanceC2SPacket(buf.readDouble());
    }

    public static void handle(AdjustGrabDistanceC2SPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null) {
                GrabManager.setGrabDistance(player, msg.newDistance);
            }
        });
        ctx.setPacketHandled(true);
    }
}
