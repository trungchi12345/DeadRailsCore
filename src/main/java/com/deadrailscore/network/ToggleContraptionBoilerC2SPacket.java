package com.deadrailscore.network;

import com.deadrailscore.module2_train.CreateTrainBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record ToggleContraptionBoilerC2SPacket(int contraptionEntityId, BlockPos localPos, boolean feedHeldFuel) {

    public static void encode(ToggleContraptionBoilerC2SPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.contraptionEntityId);
        buf.writeBlockPos(msg.localPos);
        buf.writeBoolean(msg.feedHeldFuel);
    }

    public static ToggleContraptionBoilerC2SPacket decode(FriendlyByteBuf buf) {
        return new ToggleContraptionBoilerC2SPacket(
                buf.readInt(),
                buf.readBlockPos(),
                buf.readBoolean()
        );
    }

    public static void handle(ToggleContraptionBoilerC2SPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null) {
                CreateTrainBridge.handleServerBoilerInteract(
                        player, msg.contraptionEntityId, msg.localPos, msg.feedHeldFuel);
            }
        });
        ctx.setPacketHandled(true);
    }
}