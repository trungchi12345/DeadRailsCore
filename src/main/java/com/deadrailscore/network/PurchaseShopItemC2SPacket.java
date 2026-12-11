package com.deadrailscore.network;

import com.deadrailscore.module4_shop.MerchantType;
import com.deadrailscore.module4_shop.StationShopCatalog;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record PurchaseShopItemC2SPacket(BlockPos merchantPos, MerchantType merchantType, int entryIndex) {
    public static void encode(PurchaseShopItemC2SPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.merchantPos);
        buf.writeEnum(msg.merchantType);
        buf.writeInt(msg.entryIndex);
    }

    public static PurchaseShopItemC2SPacket decode(FriendlyByteBuf buf) {
        return new PurchaseShopItemC2SPacket(
                buf.readBlockPos(),
                buf.readEnum(MerchantType.class),
                buf.readInt()
        );
    }

    public static void handle(PurchaseShopItemC2SPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player != null) {
                StationShopCatalog.tryPurchase(player, msg.merchantPos, msg.merchantType, msg.entryIndex);
            }
        });
        ctx.setPacketHandled(true);
    }
}