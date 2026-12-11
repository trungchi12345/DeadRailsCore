package com.deadrailscore.network;

import com.deadrailscore.DeadRailsCore;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public class NetworkHandler {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DeadRailsCore.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int packetId = 0;

    private static int nextId() {
        return packetId++;
    }

    public static void register() {
        CHANNEL.messageBuilder(GrabEntityC2SPacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .encoder(GrabEntityC2SPacket::encode)
                .decoder(GrabEntityC2SPacket::decode)
                .consumerMainThread(GrabEntityC2SPacket::handle)
                .add();

        CHANNEL.messageBuilder(AdjustGrabDistanceC2SPacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .encoder(AdjustGrabDistanceC2SPacket::encode)
                .decoder(AdjustGrabDistanceC2SPacket::decode)
                .consumerMainThread(AdjustGrabDistanceC2SPacket::handle)
                .add();

        CHANNEL.messageBuilder(ThrowGrabbedC2SPacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .encoder(ThrowGrabbedC2SPacket::encode)
                .decoder(ThrowGrabbedC2SPacket::decode)
                .consumerMainThread(ThrowGrabbedC2SPacket::handle)
                .add();

        CHANNEL.messageBuilder(WeldEntityC2SPacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .encoder(WeldEntityC2SPacket::encode)
                .decoder(WeldEntityC2SPacket::decode)
                .consumerMainThread(WeldEntityC2SPacket::handle)
                .add();

        CHANNEL.messageBuilder(SyncGrabbedStateS2CPacket.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncGrabbedStateS2CPacket::encode)
                .decoder(SyncGrabbedStateS2CPacket::decode)
                .consumerMainThread(SyncGrabbedStateS2CPacket::handle)
                .add();

        CHANNEL.messageBuilder(SyncBalanceS2CPacket.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncBalanceS2CPacket::encode)
                .decoder(SyncBalanceS2CPacket::decode)
                .consumerMainThread(SyncBalanceS2CPacket::handle)
                .add();

        CHANNEL.messageBuilder(SyncTrainHudS2CPacket.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncTrainHudS2CPacket::encode)
                .decoder(SyncTrainHudS2CPacket::decode)
                .consumerMainThread(SyncTrainHudS2CPacket::handle)
                .add();

        CHANNEL.messageBuilder(PurchaseShopItemC2SPacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .encoder(PurchaseShopItemC2SPacket::encode)
                .decoder(PurchaseShopItemC2SPacket::decode)
                .consumerMainThread(PurchaseShopItemC2SPacket::handle)
                .add();

        CHANNEL.messageBuilder(ToggleContraptionBoilerC2SPacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .encoder(ToggleContraptionBoilerC2SPacket::encode)
                .decoder(ToggleContraptionBoilerC2SPacket::decode)
                .consumerMainThread(ToggleContraptionBoilerC2SPacket::handle)
                .add();
    }

    public static <MSG> void sendToServer(MSG message) {
        CHANNEL.sendToServer(message);
    }

    public static <MSG> void sendToPlayer(MSG message, ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    public static <MSG> void sendToTrackingAndSelf(MSG message, ServerPlayer player) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player), message);
    }
}
