package com.deadrailscore.mixin;

import com.deadrailscore.module1_physics.GrabManager;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hooks ItemEntity.tick() to ensure grabbed items remain weightless,
 * do not get picked up into inventory while telekinetically held,
 * and stay compatible with ItemPhysic Full's custom physics loop.
 */
@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {

    @Inject(method = "tick", at = @At("HEAD"))
    private void deadrailscore$onTickHead(CallbackInfo ci) {
        ItemEntity self = (ItemEntity) (Object) this;
        if (GrabManager.isEntityGrabbed(self)) {
            self.setNoGravity(true);
            self.fallDistance = 0.0F;
            // Prevent accidental inventory pickup while dragging in front of the player
            self.setPickUpDelay(3);
        }
    }

    @Inject(method = "tick", at = @At("RETURN"))
    private void deadrailscore$onTickReturn(CallbackInfo ci) {
        ItemEntity self = (ItemEntity) (Object) this;
        if (GrabManager.isEntityGrabbed(self)) {
            // Re-assert noGravity after ItemPhysic or vanilla tick runs
            self.setNoGravity(true);
        }
    }
}
