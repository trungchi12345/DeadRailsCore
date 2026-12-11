package com.deadrailscore.module2_train;

import com.deadrailscore.DeadRailsCore;
import com.deadrailscore.network.NetworkHandler;
import com.deadrailscore.network.ToggleContraptionBoilerC2SPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = DeadRailsCore.MOD_ID, value = Dist.CLIENT)
public class ClientContraptionBoilerEvents {

    @SubscribeEvent
    public static void onRightClickBlockOrEntity(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isUseItem()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.screen != null) {
            return;
        }
        if (!CreateTrainBridge.isCreateLoaded()) {
            return;
        }

        CreateTrainBridge.BoilerHitTarget hit = CreateTrainBridge.raycastBoilerOnContraption(player, 5.0);
        if (hit != null) {
            ItemStack main = player.getMainHandItem();
            ItemStack off = player.getOffhandItem();
            boolean hasFuel = TrainBoilerBlockEntity.getFuelValue(main) > 0.0 || TrainBoilerBlockEntity.getFuelValue(off) > 0.0;
            boolean feedFuel = hasFuel && !player.isShiftKeyDown();

            NetworkHandler.sendToServer(new ToggleContraptionBoilerC2SPacket(
                    hit.contraptionEntity().getId(),
                    hit.localPos(),
                    feedFuel
            ));
            event.setCanceled(true);
            event.setSwingHand(true);
        }
    }
}
