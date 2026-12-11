package com.deadrailscore.network;

import com.deadrailscore.module1_physics.GrabManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record WeldEntityC2SPacket(BlockPos hitPos, Direction hitFace) {
    public static void encode(WeldEntityC2SPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.hitPos);
        buf.writeEnum(msg.hitFace);
    }

    public static WeldEntityC2SPacket decode(FriendlyByteBuf buf) {
        return new WeldEntityC2SPacket(buf.readBlockPos(), buf.readEnum(Direction.class));
    }

    public static void handle(WeldEntityC2SPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null) {
                GrabManager.tryWeldGrabbed(player, msg.hitPos, msg.hitFace);
            }
        });
        ctx.setPacketHandled(true);
    }
}
