package com.deadrailscore.network;

import com.deadrailscore.module2_train.ClientTrainHudData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SyncTrainHudS2CPacket(boolean nearTrain, double fuelPercent, double speedKmh, double distanceKm, boolean throttleOn) {
    public static void encode(SyncTrainHudS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.nearTrain);
        buf.writeDouble(msg.fuelPercent);
        buf.writeDouble(msg.speedKmh);
        buf.writeDouble(msg.distanceKm);
        buf.writeBoolean(msg.throttleOn);
    }

    public static SyncTrainHudS2CPacket decode(FriendlyByteBuf buf) {
        return new SyncTrainHudS2CPacket(
                buf.readBoolean(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readBoolean()
        );
    }

    public static void handle(SyncTrainHudS2CPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientTrainHudData.update(msg.nearTrain, msg.fuelPercent, msg.speedKmh, msg.distanceKm, msg.throttleOn)));
        ctx.setPacketHandled(true);
    }
}
