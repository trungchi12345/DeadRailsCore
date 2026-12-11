package com.deadrailscore.module5_progression;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;

import java.util.EnumSet;

public class MountedBanditAttackGoal extends Goal {
    private final Mob bandit;
    private int shootCooldown = 20;

    public MountedBanditAttackGoal(Mob bandit) {
        this.bandit = bandit;
        this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return bandit.isAlive() && bandit.getTarget() != null && bandit.getTarget().isAlive();
    }

    @Override
    public boolean canContinueToUse() {
        return canUse();
    }

    @Override
    public void tick() {
        LivingEntity target = bandit.getTarget();
        if (target == null || !target.isAlive()) return;

        double distSq = bandit.distanceToSqr(target);
        double dist = Math.sqrt(distSq);

        // Turn bandit look towards target
        bandit.getLookControl().setLookAt(target, 30.0F, 30.0F);

        // Control movement of mount or bandit
        Entity vehicle = bandit.getVehicle();
        boolean isShotgun = TaCZGunHelper.isShotgun(bandit.getMainHandItem());
        double desiredMinDist = isShotgun ? 6.0 : 12.0;
        double desiredMaxDist = isShotgun ? 16.0 : 26.0;

        if (vehicle instanceof Mob mount && mount.isAlive()) {
            mount.getLookControl().setLookAt(target, 30.0F, 30.0F);
            if (dist > desiredMaxDist) {
                mount.getNavigation().moveTo(target, 1.35);
            } else if (dist < desiredMinDist) {
                mount.getNavigation().stop();
            } else {
                mount.getNavigation().moveTo(target, 0.90);
            }
        } else {
            if (dist > desiredMaxDist) {
                bandit.getNavigation().moveTo(target, 1.25);
            } else if (dist < desiredMinDist) {
                bandit.getNavigation().stop();
            } else {
                bandit.getNavigation().moveTo(target, 0.85);
            }
        }

        // Countdown shoot cooldown
        if (shootCooldown > 0) {
            shootCooldown--;
        }

        // Perform ranged shooting attack when in range and has line of sight
        if (shootCooldown <= 0 && dist <= 32.0 && bandit.getSensing().hasLineOfSight(target)) {
            if (bandit.level() instanceof ServerLevel serverLevel) {
                ItemStack gunStack = bandit.getMainHandItem();
                bandit.swing(InteractionHand.MAIN_HAND);
                shootCooldown = TaCZGunHelper.performBanditGunShot(serverLevel, bandit, target, gunStack);
            }
        }
    }
}
