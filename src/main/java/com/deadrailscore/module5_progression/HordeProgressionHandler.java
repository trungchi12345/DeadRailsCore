package com.deadrailscore.module5_progression;

import com.deadrailscore.config.DeadRailsConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Tracks Z-axis kilometer progression (100 blocks = 1km, goal 80km),
 * triggers 10km Safe Zone checkpoints, and spawns distance-scaled Day/Night/Blood Moon hordes.
 * Configures Zombie 35 HP & daylight burn immunity, and mounted Outlaw Bandits with TaCZ guns.
 */
public class HordeProgressionHandler {

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) return;
        if (event.getEntity() instanceof Zombie zombie && !(zombie instanceof Husk)) {
            if (!zombie.getTags().contains("deadrailscore:zombie")) {
                zombie.addTag("deadrailscore:zombie");
                AttributeInstance maxHealth = zombie.getAttribute(Attributes.MAX_HEALTH);
                if (maxHealth != null) {
                    maxHealth.setBaseValue(35.0);
                    zombie.setHealth(35.0F);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        if (event.getEntity().level().isClientSide()) return;
        if (event.getEntity() instanceof Zombie zombie) {
            if (zombie.isOnFire() && zombie.level().isDay() && zombie.level().canSeeSky(zombie.blockPosition())) {
                zombie.clearFire();
            }
        }
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.level.isClientSide) return;
        if (!(event.level instanceof ServerLevel serverLevel)) return;
        if (serverLevel.dimension() != Level.OVERWORLD) return;
        if (serverLevel.getGameTime() % 60 != 0) return; // Run every 3 seconds

        SafeZoneSavedData data = SafeZoneSavedData.get(serverLevel);
        double blocksPerKm = DeadRailsConfig.BLOCKS_PER_KM.get();
        double goalKm = DeadRailsConfig.GOAL_KM.get();
        int checkpointInterval = (int) Math.max(1, Math.round(DeadRailsConfig.CHECKPOINT_INTERVAL_KM.get()));

        // 1. Evaluate Blood Moon at nightfall
        long dayTime = serverLevel.getDayTime();
        long currentDay = dayTime / 24000L;
        boolean isNight = serverLevel.isNight();
        if (isNight && data.getLastEvaluatedDay() != currentDay) {
            boolean bloodMoon = serverLevel.random.nextFloat() < 0.25f;
            data.setBloodMoonActive(bloodMoon, currentDay);
            if (bloodMoon) {
                for (ServerPlayer p : serverLevel.players()) {
                    p.sendSystemMessage(Component.translatable("message.deadrailscore.blood_moon")
                            .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
                }
            }
        } else if (!isNight && data.isBloodMoonActive()) {
            data.setBloodMoonActive(false, currentDay);
        }

        // 2. Check player Z-axis kilometer progression & spawn dynamic hordes
        for (ServerPlayer player : serverLevel.players()) {
            if (player.isSpectator()) continue;

            double km = Math.min(goalKm, Math.abs(player.getZ()) / blocksPerKm);

            // Trigger 10km Safe Zone checkpoints
            int passedCheckpoint = ((int) (km / checkpointInterval)) * checkpointInterval;
            if (passedCheckpoint >= checkpointInterval && !data.hasCheckpoint(passedCheckpoint)) {
                int signZ = player.getZ() < 0 ? -1 : 1;
                int checkpointZ = (int) Math.round(signZ * passedCheckpoint * blocksPerKm);
                data.generateCheckpoint(serverLevel, passedCheckpoint, player.getBlockX(), checkpointZ);
            }

            // Skip spawning if player is inside a Safe Zone radius (within 24 blocks of a 10km checkpoint)
            double remainderBlocks = Math.abs(player.getZ()) % (checkpointInterval * blocksPerKm);
            if (km >= 1.0 && (remainderBlocks < 24.0 || (checkpointInterval * blocksPerKm - remainderBlocks) < 24.0)) {
                continue;
            }

            trySpawnHordeAroundPlayer(serverLevel, player, km, isNight, data.isBloodMoonActive());
        }
    }

    private static void trySpawnHordeAroundPlayer(ServerLevel level, ServerPlayer player, double km,
                                                  boolean isNight, boolean bloodMoon) {
        RandomSource rand = level.random;
        double mult = bloodMoon
                ? DeadRailsConfig.BLOOD_MOON_SPAWN_MULTIPLIER.get()
                : (isNight ? DeadRailsConfig.NIGHT_SPAWN_MULTIPLIER.get() : DeadRailsConfig.DAY_SPAWN_MULTIPLIER.get());

        if (rand.nextDouble() > Math.min(0.85, 0.12 * mult)) {
            return;
        }

        int count = bloodMoon ? (2 + rand.nextInt(3)) : (isNight ? (1 + rand.nextInt(2)) : 1);
        for (int i = 0; i < count; i++) {
            double angle = rand.nextDouble() * Math.PI * 2.0;
            double dist = 18.0 + rand.nextDouble() * 14.0;
            int spawnX = (int) Math.round(player.getX() + Math.cos(angle) * dist);
            int spawnZ = (int) Math.round(player.getZ() + Math.sin(angle) * dist);
            int spawnY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawnX, spawnZ);

            BlockPos spawnPos = new BlockPos(spawnX, spawnY, spawnZ);
            if (!level.getBlockState(spawnPos.below()).isSolid()) continue;

            Mob mob = createScaledMob(level, km, isNight, bloodMoon, rand);
            if (mob != null) {
                spawnAndSetupMob(level, mob, spawnX, spawnY, spawnZ, km, rand);
            }
        }
    }

    private static void spawnAndSetupMob(ServerLevel level, Mob mob, int spawnX, int spawnY, int spawnZ, double km, RandomSource rand) {
        mob.moveTo(spawnX + 0.5, spawnY, spawnZ + 0.5, rand.nextFloat() * 360.0F, 0.0F);

        if (mob.getTags().contains("deadrailscore:bandit")) {
            Horse horse = EntityType.HORSE.create(level);
            if (horse != null) {
                horse.setTamed(true);
                horse.setCustomName(Component.literal("Bandit Steed"));
                AttributeInstance hp = horse.getAttribute(Attributes.MAX_HEALTH);
                if (hp != null) {
                    hp.setBaseValue(40.0);
                    horse.setHealth(40.0F);
                }
                AttributeInstance spd = horse.getAttribute(Attributes.MOVEMENT_SPEED);
                if (spd != null) {
                    spd.setBaseValue(0.30);
                }
                horse.moveTo(spawnX + 0.5, spawnY, spawnZ + 0.5, rand.nextFloat() * 360.0F, 0.0F);
                level.addFreshEntity(horse);

                scaleAttributesByKm(mob, km);
                level.addFreshEntity(mob);
                mob.startRiding(horse, true);
                return;
            }
        }

        scaleAttributesByKm(mob, km);
        level.addFreshEntity(mob);
    }

    private static Mob createScaledMob(ServerLevel level, double km, boolean isNight, boolean bloodMoon, RandomSource rand) {
        float roll = rand.nextFloat();

        if (!isNight) {
            if (roll < 0.35f) {
                return createOutlawBandit(level, rand);
            }
            return configureZombie(EntityType.ZOMBIE.create(level));
        }

        if (km >= 30.0 && (bloodMoon || roll < 0.25f)) {
            if (rand.nextBoolean()) {
                WitherSkeleton vampire = EntityType.WITHER_SKELETON.create(level);
                if (vampire != null) {
                    vampire.setCustomName(Component.literal("Vampire").withStyle(ChatFormatting.DARK_RED));
                    vampire.addTag("deadrailscore:vampire");
                    vampire.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
                    vampire.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 12000, 1));
                    vampire.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 12000, 0));
                }
                return vampire;
            } else {
                Husk werewolf = EntityType.HUSK.create(level);
                if (werewolf != null) {
                    werewolf.setCustomName(Component.literal("Werewolf").withStyle(ChatFormatting.GRAY));
                    werewolf.addTag("deadrailscore:werewolf");
                    werewolf.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 12000, 2));
                    werewolf.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 12000, 1));
                }
                return werewolf;
            }
        }

        if (km >= 20.0 && roll < 0.55f) {
            Zombie armored = EntityType.ZOMBIE.create(level);
            if (armored != null) {
                armored.setCustomName(Component.literal("Armored Zombie"));
                armored.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
                armored.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
                configureZombie(armored);
            }
            return armored;
        }

        if (km >= 10.0 && roll < 0.80f) {
            Zombie runner = EntityType.ZOMBIE.create(level);
            if (runner != null) {
                runner.setCustomName(Component.literal("Runner"));
                runner.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 12000, 1));
                configureZombie(runner);
            }
            return runner;
        }

        return configureZombie(EntityType.ZOMBIE.create(level));
    }

    private static Zombie configureZombie(Zombie zombie) {
        if (zombie == null) return null;
        zombie.addTag("deadrailscore:zombie");
        AttributeInstance maxHealth = zombie.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(35.0);
            zombie.setHealth(35.0F);
        }
        return zombie;
    }

    private static Pillager createOutlawBandit(ServerLevel level, RandomSource rand) {
        Pillager bandit = EntityType.PILLAGER.create(level);
        if (bandit == null) return null;

        bandit.setCustomName(Component.literal("Outlaw Bandit").withStyle(ChatFormatting.RED));
        bandit.addTag("deadrailscore:bandit");

        ItemStack gun = TaCZGunHelper.createRandomBanditGun(rand);
        bandit.setItemSlot(EquipmentSlot.MAINHAND, gun);
        bandit.setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        bandit.setDropChance(EquipmentSlot.OFFHAND, 0.0F);

        bandit.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(bandit, Player.class, true));
        bandit.goalSelector.addGoal(1, new MountedBanditAttackGoal(bandit));

        return bandit;
    }

    private static void scaleAttributesByKm(Mob mob, double km) {
        if (mob instanceof Zombie zombie && !zombie.getTags().contains("deadrailscore:werewolf")) {
            AttributeInstance maxHealth = zombie.getAttribute(Attributes.MAX_HEALTH);
            if (maxHealth != null) {
                maxHealth.setBaseValue(35.0);
                zombie.setHealth(35.0F);
            }
        } else {
            double scale = 1.0 + (km * 0.025);
            AttributeInstance maxHealth = mob.getAttribute(Attributes.MAX_HEALTH);
            if (maxHealth != null) {
                maxHealth.setBaseValue(maxHealth.getBaseValue() * scale);
                mob.setHealth((float) maxHealth.getValue());
            }
        }

        AttributeInstance speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.setBaseValue(speed.getBaseValue() * Math.min(1.5, 1.0 + km * 0.005));
        }
        AttributeInstance armor = mob.getAttribute(Attributes.ARMOR);
        if (armor != null) {
            armor.setBaseValue(armor.getBaseValue() + Math.min(10.0, km * 0.15));
        }
    }
}