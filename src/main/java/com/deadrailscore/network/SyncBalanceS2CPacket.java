package com.deadrailscore.network;

import com.deadrailscore.module3_economy.ClientEconomyData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SyncBalanceS2CPacket(int balance) {
    public static void encode(SyncBalanceS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.balance);
    }

    public static SyncBalanceS2CPacket decode(FriendlyByteBuf buf) {
        return new SyncBalanceS2CPacket(buf.readInt());
    }

    public static void handle(SyncBalanceS2CPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientEconomyData.setBalance(msg.balance)));
        ctx.setPacketHandled(true);
    }
}
