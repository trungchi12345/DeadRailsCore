package com.deadrailscore.network;

import com.deadrailscore.module1_physics.GrabManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record GrabEntityC2SPacket(int entityId, boolean startGrab, double distance) {
    public static void encode(GrabEntityC2SPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.entityId);
        buf.writeBoolean(msg.startGrab);
        buf.writeDouble(msg.distance);
    }

    public static GrabEntityC2SPacket decode(FriendlyByteBuf buf) {
        return new GrabEntityC2SPacket(buf.readInt(), buf.readBoolean(), buf.readDouble());
    }

    public static void handle(GrabEntityC2SPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;
            if (msg.startGrab) {
                GrabManager.tryStartGrab(player, msg.entityId, msg.distance);
            } else {
                GrabManager.releaseGrab(player);
            }
        });
        ctx.setPacketHandled(true);
    }
}
