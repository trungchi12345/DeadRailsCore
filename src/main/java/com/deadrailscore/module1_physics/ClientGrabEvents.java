package com.deadrailscore.module1_physics;

import com.deadrailscore.DeadRailsCore;
import com.deadrailscore.config.DeadRailsConfig;
import com.deadrailscore.network.AdjustGrabDistanceC2SPacket;
import com.deadrailscore.network.GrabEntityC2SPacket;
import com.deadrailscore.network.NetworkHandler;
import com.deadrailscore.network.ThrowGrabbedC2SPacket;
import com.deadrailscore.network.WeldEntityC2SPacket;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

/**
 * Client-side input handler for Roblox-style telekinetic grabbing:
 * - Hold Right-Click on ItemEntity (empty hand, Welder, or Burlap Sack) to grab
 * - Mouse wheel to adjust anchor distance (1.5 - 4.5 blocks)
 * - Left-Click to throw
 * - Press F to weld metallic/wood items against a block/train contraption
 */
@Mod.EventBusSubscriber(modid = DeadRailsCore.MOD_ID, value = Dist.CLIENT)
public class ClientGrabEvents {

    public static final KeyMapping WELD_KEY = new KeyMapping(
            "key.deadrailscore.weld",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_F,
            "key.categories.deadrailscore"
    );

    private static boolean isHoldingGrab = false;
    private static double localAnchorDistance = 2.5;

    @Mod.EventBusSubscriber(modid = DeadRailsCore.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class KeyRegistration {
        @SubscribeEvent
        public static void registerKeys(RegisterKeyMappingsEvent event) {
            event.register(WELD_KEY);
        }
    }

    private static boolean canUseGrabber(Player player) {
        ItemStack main = player.getMainHandItem();
        return main.isEmpty()
                || main.getItem() instanceof WelderItem
                || main.getItem() instanceof BurlapSackItem;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.screen != null) {
            if (isHoldingGrab) {
                isHoldingGrab = false;
                NetworkHandler.sendToServer(new GrabEntityC2SPacket(-1, false, 0.0));
            }
            return;
        }

        boolean rightDown = mc.options.keyUse.isDown();
        if (isHoldingGrab && !rightDown) {
            isHoldingGrab = false;
            NetworkHandler.sendToServer(new GrabEntityC2SPacket(-1, false, 0.0));
            return;
        }

        if (isHoldingGrab && WELD_KEY.consumeClick()) {
            HitResult hit = mc.hitResult;
            if (hit instanceof BlockHitResult blockHit && hit.getType() == HitResult.Type.BLOCK) {
                NetworkHandler.sendToServer(new WeldEntityC2SPacket(blockHit.getBlockPos(), blockHit.getDirection()));
            }
        }
    }

    @SubscribeEvent
    public static void onMouseButton(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || mc.screen != null) return;

        // Right-click: start telekinetic grab if aiming at an ItemEntity
        if (event.isUseItem()) {
            if (player.isShiftKeyDown() && player.getMainHandItem().getItem() instanceof BurlapSackItem) {
                // Allow Shift + Right-Click to dump the Burlap Sack normally
                return;
            }
            if (!isHoldingGrab && canUseGrabber(player)) {
                ItemEntity target = GrabManager.raycastItemEntity(player, DeadRailsConfig.GRAB_MAX_REACH.get());
                if (target != null) {
                    isHoldingGrab = true;
                    localAnchorDistance = DeadRailsConfig.GRAB_DEFAULT_DISTANCE.get();
                    NetworkHandler.sendToServer(new GrabEntityC2SPacket(target.getId(), true, localAnchorDistance));
                    event.setCanceled(true);
                    event.setSwingHand(false);
                }
            }
        }

        // Left-click while grabbing: throw item forward
        if (event.isAttack() && isHoldingGrab) {
            isHoldingGrab = false;
            NetworkHandler.sendToServer(new ThrowGrabbedC2SPacket());
            event.setCanceled(true);
            event.setSwingHand(true);
        }
    }

    @SubscribeEvent
    public static void onMouseScroll(InputEvent.MouseScrollingEvent event) {
        if (!isHoldingGrab) return;
        double min = DeadRailsConfig.GRAB_MIN_DISTANCE.get();
        double max = DeadRailsConfig.GRAB_MAX_DISTANCE.get();
        localAnchorDistance = Math.max(min, Math.min(max, localAnchorDistance + event.getScrollDelta() * 0.25));
        NetworkHandler.sendToServer(new AdjustGrabDistanceC2SPacket(localAnchorDistance));
        event.setCanceled(true);
    }
}
