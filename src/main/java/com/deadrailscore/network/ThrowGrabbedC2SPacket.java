package com.deadrailscore.network;

import com.deadrailscore.module1_physics.GrabManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ThrowGrabbedC2SPacket() {
    public static void encode(ThrowGrabbedC2SPacket msg, FriendlyByteBuf buf) {
    }

    public static ThrowGrabbedC2SPacket decode(FriendlyByteBuf buf) {
        return new ThrowGrabbedC2SPacket();
    }

    public static void handle(ThrowGrabbedC2SPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null) {
                GrabManager.throwGrabbed(player);
            }
        });
        ctx.setPacketHandled(true);
    }
}
