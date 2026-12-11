package com.deadrailscore.module5_progression;

import com.deadrailscore.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

public class SentryTurretBlockEntity extends BlockEntity {
    private static final double RANGE = 18.0;
    private static final float DAMAGE = 6.0F;

    public SentryTurretBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SENTRY_TURRET.get(), pos, state);
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, SentryTurretBlockEntity be) {
        if (level.getGameTime() % 15 != 0 || !(level instanceof ServerLevel serverLevel)) {
            return;
        }

        Vec3 origin = Vec3.atCenterOf(pos).add(0, 0.45, 0);
        AABB searchBox = new AABB(pos).inflate(RANGE);
        List<Monster> targets = serverLevel.getEntitiesOfClass(Monster.class, searchBox,
                m -> m.isAlive() && !m.isRemoved());

        if (targets.isEmpty()) return;

        targets.sort(Comparator.comparingDouble(m -> m.distanceToSqr(origin)));
        for (Monster target : targets) {
            Vec3 targetCenter = target.getBoundingBox().getCenter();
            HitResult clip = serverLevel.clip(new ClipContext(
                    origin, targetCenter, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target));
            if (clip.getType() == HitResult.Type.BLOCK &&
                    clip.getLocation().distanceToSqr(origin) < origin.distanceToSqr(targetCenter) - 0.5) {
                continue;
            }

            // Fire shot
            target.hurt(serverLevel.damageSources().generic(), DAMAGE);
            serverLevel.playSound(null, pos, SoundEvents.CROSSBOW_SHOOT, SoundSource.BLOCKS, 0.9f, 1.3f);

            // Spawn tracer particles
            Vec3 step = targetCenter.subtract(origin).normalize().scale(0.6);
            int steps = (int) Math.min(25, origin.distanceTo(targetCenter) / 0.6);
            for (int i = 1; i <= steps; i++) {
                Vec3 p = origin.add(step.scale(i));
                serverLevel.sendParticles(ParticleTypes.CRIT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
            break;
        }
    }
}
