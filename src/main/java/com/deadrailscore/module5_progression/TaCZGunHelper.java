package com.deadrailscore.module5_progression;

import com.deadrailscore.DeadRailsCore;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class TaCZGunHelper {
    private static final String TACZ_MOD_ID = "tacz";

    private static final String[] PISTOL_GUN_IDS = {
            "tacz:glock_17",
            "tacz:m1911",
            "tacz:cz75",
            "tacz:deagle",
            "tacz:python",
            "tacz:tt33"
    };

    private static final String[] SHOTGUN_GUN_IDS = {
            "tacz:db_short",
            "tacz:remington_870",
            "tacz:m1014",
            "tacz:m870",
            "tacz:db_long",
            "tacz:browning_auto_5"
    };

    public static boolean isTaCZLoaded() {
        return ModList.get().isLoaded(TACZ_MOD_ID);
    }

    public static ItemStack createRandomBanditGun(RandomSource random) {
        if (!isTaCZLoaded()) {
            return new ItemStack(Items.CROSSBOW);
        }

        try {
            boolean choosePistol = random.nextBoolean();
            String[] gunPool = choosePistol ? PISTOL_GUN_IDS : SHOTGUN_GUN_IDS;
            String chosenGunId = gunPool[random.nextInt(gunPool.length)];

            Item taczGunItem = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "modern_kinetic_gun"));
            if (taczGunItem == null || taczGunItem == Items.AIR) {
                taczGunItem = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "gun"));
            }

            if (taczGunItem != null && taczGunItem != Items.AIR) {
                ItemStack gunStack = new ItemStack(taczGunItem);
                CompoundTag nbt = gunStack.getOrCreateTag();
                nbt.putString("GunId", chosenGunId);
                nbt.putString("GunFireMode", "SEMI");
                nbt.putInt("GunCurrentAmmoCount", 8);
                return gunStack;
            }

            List<Item> candidateItems = new ArrayList<>();
            for (Map.Entry<ResourceKey<Item>, Item> entry : ForgeRegistries.ITEMS.getEntries()) {
                ResourceLocation key = entry.getKey().location();
                if (TACZ_MOD_ID.equals(key.getNamespace())) {
                    String p = key.getPath().toLowerCase();
                    if (choosePistol && (p.contains("pistol") || p.contains("glock") || p.contains("1911") || p.contains("deagle"))) {
                        candidateItems.add(entry.getValue());
                    } else if (!choosePistol && (p.contains("shotgun") || p.contains("870") || p.contains("db_") || p.contains("m1014"))) {
                        candidateItems.add(entry.getValue());
                    }
                }
            }

            if (!candidateItems.isEmpty()) {
                Item selectedItem = candidateItems.get(random.nextInt(candidateItems.size()));
                return new ItemStack(selectedItem);
            }
        } catch (Throwable t) {
            DeadRailsCore.LOGGER.warn("Failed creating TaCZ gun stack: {}", t.getMessage());
        }

        return new ItemStack(Items.CROSSBOW);
    }

    public static boolean isShotgun(ItemStack gunStack) {
        if (gunStack == null || gunStack.isEmpty()) return false;
        if (gunStack.hasTag()) {
            String gunId = gunStack.getTag().getString("GunId").toLowerCase();
            if (gunId.contains("shotgun") || gunId.contains("870") || gunId.contains("db_") || gunId.contains("m1014")) {
                return true;
            }
        }
        ResourceLocation regKey = ForgeRegistries.ITEMS.getKey(gunStack.getItem());
        if (regKey != null) {
            String p = regKey.getPath().toLowerCase();
            return p.contains("shotgun") || p.contains("870") || p.contains("db_");
        }
        return false;
    }

    public static int performBanditGunShot(ServerLevel level, Mob bandit, LivingEntity target, ItemStack gunStack) {
        boolean shotgun = isShotgun(gunStack);

        // Attempt API reflection if TaCZ is loaded
        tryTaCZReflectionShoot(level, bandit, target, gunStack);

        Vec3 eyePos = bandit.getEyePosition(1.0F);
        Vec3 targetPos = target.getEyePosition(1.0F).subtract(0.0, 0.2, 0.0);
        Vec3 baseDir = targetPos.subtract(eyePos).normalize();
        RandomSource rand = level.random;

        if (shotgun) {
            // Shotgun: 7 pellets, high spread, heavy blast sound, 50 tick cooldown (~2.5s)
            level.playSound(null, bandit.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.2F, 1.3F);

            for (int i = 0; i < 7; i++) {
                Vec3 spreadDir = baseDir.add(
                        (rand.nextDouble() - 0.5) * 0.22,
                        (rand.nextDouble() - 0.5) * 0.22,
                        (rand.nextDouble() - 0.5) * 0.22
                ).normalize();

                spawnTracerParticles(level, eyePos, spreadDir, 28.0);
                raycastAndDamage(level, bandit, target, eyePos, spreadDir, 28.0, 4.0F);
            }
            return 50;
        } else {
            // Pistol: 1 accurate bullet, pistol sound, 22 tick cooldown (~1.1s)
            level.playSound(null, bandit.blockPosition(), SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.HOSTILE, 1.0F, 1.8F);
            level.playSound(null, bandit.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.5F, 1.9F);

            Vec3 spreadDir = baseDir.add(
                    (rand.nextDouble() - 0.5) * 0.04,
                    (rand.nextDouble() - 0.5) * 0.04,
                    (rand.nextDouble() - 0.5) * 0.04
            ).normalize();

            spawnTracerParticles(level, eyePos, spreadDir, 32.0);
            raycastAndDamage(level, bandit, target, eyePos, spreadDir, 32.0, 8.0F);
            return 22;
        }
    }

    private static void spawnTracerParticles(ServerLevel level, Vec3 start, Vec3 dir, double maxDist) {
        int steps = 12;
        double stepLen = maxDist / steps;
        for (int i = 1; i <= steps; i++) {
            Vec3 pos = start.add(dir.scale(i * stepLen));
            level.sendParticles(ParticleTypes.SMOKE, pos.x, pos.y, pos.z, 1, 0.02, 0.02, 0.02, 0.01);
            if (i % 3 == 0) {
                level.sendParticles(ParticleTypes.CRIT, pos.x, pos.y, pos.z, 1, 0.01, 0.01, 0.01, 0.0);
            }
        }
    }

    private static void raycastAndDamage(ServerLevel level, Mob bandit, LivingEntity target, Vec3 start, Vec3 dir, double maxDist, float damage) {
        Vec3 end = start.add(dir.scale(maxDist));
        AABB box = target.getBoundingBox().inflate(0.5);
        var hitOpt = box.clip(start, end);
        if (hitOpt.isPresent() || start.distanceToSqr(target.position()) <= maxDist * maxDist) {
            target.hurt(level.damageSources().mobAttack(bandit), damage);
        }
    }

    private static void tryTaCZReflectionShoot(ServerLevel level, Mob bandit, LivingEntity target, ItemStack gunStack) {
        if (!isTaCZLoaded() || gunStack == null || gunStack.isEmpty()) return;
        try {
            Class<?> itemClass = gunStack.getItem().getClass();
            Method shootMethod = findMethod(itemClass, "shoot", Mob.class, ItemStack.class);
            if (shootMethod == null) {
                shootMethod = findMethod(itemClass, "shoot", LivingEntity.class, ItemStack.class);
            }
            if (shootMethod != null) {
                shootMethod.invoke(gunStack.getItem(), bandit, gunStack);
            }
        } catch (Throwable ignored) {
        }
    }

    private static Method findMethod(Class<?> clazz, String methodName, Class<?>... parameterTypes) {
        Class<?> current = clazz;
        while (current != null && current != Object.class) {
            try {
                Method m = current.getDeclaredMethod(methodName, parameterTypes);
                m.setAccessible(true);
                return m;
            } catch (NoSuchMethodException e) {
                try {
                    Method m = current.getMethod(methodName, parameterTypes);
                    m.setAccessible(true);
                    return m;
                } catch (NoSuchMethodException ignored) {
                }
            }
            current = current.getSuperclass();
        }
        return null;
    }
}
