package com.deadrailscore.network;

import com.deadrailscore.module1_physics.GrabManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public record SyncGrabbedStateS2CPacket(UUID playerUuid, int entityId, boolean grabbed, double distance) {
    public static void encode(SyncGrabbedStateS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.playerUuid);
        buf.writeInt(msg.entityId);
        buf.writeBoolean(msg.grabbed);
        buf.writeDouble(msg.distance);
    }

    public static SyncGrabbedStateS2CPacket decode(FriendlyByteBuf buf) {
        return new SyncGrabbedStateS2CPacket(buf.readUUID(), buf.readInt(), buf.readBoolean(), buf.readDouble());
    }

    public static void handle(SyncGrabbedStateS2CPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                GrabManager.handleClientSync(msg.playerUuid, msg.entityId, msg.grabbed, msg.distance)));
        ctx.setPacketHandled(true);
    }
}
