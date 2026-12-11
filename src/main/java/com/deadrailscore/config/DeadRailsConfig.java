package com.deadrailscore.config;

import net.minecraftforge.common.ForgeConfigSpec;

import java.util.List;

public class DeadRailsConfig {
    public static final ForgeConfigSpec COMMON_SPEC;

    // Module 1: Physics Grabber & Welding
    public static final ForgeConfigSpec.DoubleValue GRAB_MAX_REACH;
    public static final ForgeConfigSpec.DoubleValue GRAB_DEFAULT_DISTANCE;
    public static final ForgeConfigSpec.DoubleValue GRAB_MIN_DISTANCE;
    public static final ForgeConfigSpec.DoubleValue GRAB_MAX_DISTANCE;
    public static final ForgeConfigSpec.DoubleValue GRAB_SPRING_STIFFNESS;
    public static final ForgeConfigSpec.DoubleValue GRAB_DAMPING;
    public static final ForgeConfigSpec.DoubleValue GRAB_THROW_VELOCITY;
    public static final ForgeConfigSpec.IntValue WELDED_ARMOR_DURABILITY;
    public static final ForgeConfigSpec.IntValue BURLAP_SACK_CAPACITY;

    // Module 2: Train Boiler & Fuel
    public static final ForgeConfigSpec.DoubleValue FUEL_COAL;
    public static final ForgeConfigSpec.DoubleValue FUEL_WOOD;
    public static final ForgeConfigSpec.DoubleValue FUEL_NEWSPAPER;
    public static final ForgeConfigSpec.DoubleValue FUEL_ZOMBIE_CORPSE;
    public static final ForgeConfigSpec.DoubleValue FUEL_BANDIT_CORPSE;
    public static final ForgeConfigSpec.DoubleValue FUEL_WOLF_CORPSE;
    public static final ForgeConfigSpec.DoubleValue FUEL_VAMPIRE_CORPSE;
    public static final ForgeConfigSpec.DoubleValue FUEL_WEREWOLF_CORPSE;
    public static final ForgeConfigSpec.DoubleValue MAX_TRAIN_SPEED_KMH;

    // Module 3: Loot Valuation & Economy
    public static final ForgeConfigSpec.IntValue VALUE_GOLD_BAR;
    public static final ForgeConfigSpec.IntValue VALUE_SILVER_CUP;
    public static final ForgeConfigSpec.IntValue VALUE_PAINTING;
    public static final ForgeConfigSpec.IntValue VALUE_MONEY_BAG;
    public static final ForgeConfigSpec.IntValue VALUE_BOND;
    public static final ForgeConfigSpec.IntValue BOUNTY_ZOMBIE;
    public static final ForgeConfigSpec.IntValue BOUNTY_BANDIT;
    public static final ForgeConfigSpec.IntValue BOUNTY_WOLF;
    public static final ForgeConfigSpec.IntValue BOUNTY_VAMPIRE;
    public static final ForgeConfigSpec.IntValue BOUNTY_WEREWOLF;
    public static final ForgeConfigSpec.BooleanValue SHARED_TEAM_BALANCE;

    // Module 4: Specialized Merchant Shops
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> GUNSMITH_ENTRIES;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> GENERAL_STORE_ENTRIES;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> DOCTOR_ENTRIES;
    public static final ForgeConfigSpec.ConfigValue<List<? extends String>> ENGINEER_ENTRIES;

    // Module 5: Distance Progression & Spawning
    public static final ForgeConfigSpec.DoubleValue BLOCKS_PER_KM;
    public static final ForgeConfigSpec.DoubleValue GOAL_KM;
    public static final ForgeConfigSpec.DoubleValue CHECKPOINT_INTERVAL_KM;
    public static final ForgeConfigSpec.DoubleValue DAY_SPAWN_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue NIGHT_SPAWN_MULTIPLIER;
    public static final ForgeConfigSpec.DoubleValue BLOOD_MOON_SPAWN_MULTIPLIER;

    // Module 6: Healing
    public static final ForgeConfigSpec.IntValue BANDAGE_USE_TICKS;
    public static final ForgeConfigSpec.DoubleValue BANDAGE_HEAL_PERCENT;
    public static final ForgeConfigSpec.DoubleValue SNAKE_OIL_HEAL_PERCENT;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("module1_physics_grabber");
        GRAB_MAX_REACH = builder.comment("Maximum raycast reach in blocks to grab a dropped ItemEntity.")
                .defineInRange("grabMaxReach", 4.5, 1.5, 12.0);
        GRAB_DEFAULT_DISTANCE = builder.comment("Default floating anchor distance in front of player eyes.")
                .defineInRange("grabDefaultDistance", 2.5, 1.0, 6.0);
        GRAB_MIN_DISTANCE = builder.comment("Minimum scroll-wheel anchor distance.")
                .defineInRange("grabMinDistance", 1.5, 0.5, 4.0);
        GRAB_MAX_DISTANCE = builder.comment("Maximum scroll-wheel anchor distance.")
                .defineInRange("grabMaxDistance", 4.5, 2.0, 10.0);
        GRAB_SPRING_STIFFNESS = builder.comment("Spring stiffness pulling the item to the anchor point.")
                .defineInRange("grabSpringStiffness", 0.45, 0.05, 2.0);
        GRAB_DAMPING = builder.comment("Velocity damping factor applied each tick while grabbed.")
                .defineInRange("grabDamping", 0.55, 0.05, 0.99);
        GRAB_THROW_VELOCITY = builder.comment("Forward velocity impulse when left-clicking to throw a grabbed item.")
                .defineInRange("grabThrowVelocity", 1.35, 0.2, 5.0);
        WELDED_ARMOR_DURABILITY = builder.comment("Durability hits a welded armor plate can absorb before breaking.")
                .defineInRange("weldedArmorDurability", 25, 1, 500);
        BURLAP_SACK_CAPACITY = builder.comment("Maximum number of physical items stored inside a Burlap Sack.")
                .defineInRange("burlapSackCapacity", 10, 1, 64);
        builder.pop();

        builder.push("module2_train_fuel");
        FUEL_COAL = builder.defineInRange("fuelCoalPercent", 25.0, 1.0, 100.0);
        FUEL_WOOD = builder.defineInRange("fuelWoodPercent", 10.0, 1.0, 100.0);
        FUEL_NEWSPAPER = builder.defineInRange("fuelNewspaperPercent", 8.0, 1.0, 100.0);
        FUEL_ZOMBIE_CORPSE = builder.defineInRange("fuelZombieCorpsePercent", 15.0, 1.0, 100.0);
        FUEL_BANDIT_CORPSE = builder.defineInRange("fuelBanditCorpsePercent", 15.0, 1.0, 100.0);
        FUEL_WOLF_CORPSE = builder.defineInRange("fuelWolfCorpsePercent", 12.0, 1.0, 100.0);
        FUEL_VAMPIRE_CORPSE = builder.defineInRange("fuelVampireCorpsePercent", 40.0, 1.0, 100.0);
        FUEL_WEREWOLF_CORPSE = builder.defineInRange("fuelWerewolfCorpsePercent", 40.0, 1.0, 100.0);
        MAX_TRAIN_SPEED_KMH = builder.defineInRange("maxTrainSpeedKmh", 65.0, 10.0, 200.0);
        builder.pop();

        builder.push("module3_economy");
        VALUE_GOLD_BAR = builder.defineInRange("valueGoldBar", 50, 1, 10000);
        VALUE_SILVER_CUP = builder.defineInRange("valueSilverCup", 25, 1, 10000);
        VALUE_PAINTING = builder.defineInRange("valuePainting", 75, 1, 10000);
        VALUE_MONEY_BAG = builder.defineInRange("valueMoneyBag", 100, 1, 10000);
        VALUE_BOND = builder.defineInRange("valueBond", 150, 1, 10000);
        BOUNTY_ZOMBIE = builder.defineInRange("bountyZombie", 10, 0, 10000);
        BOUNTY_BANDIT = builder.defineInRange("bountyBandit", 35, 0, 10000);
        BOUNTY_WOLF = builder.defineInRange("bountyWolf", 20, 0, 10000);
        BOUNTY_VAMPIRE = builder.defineInRange("bountyVampire", 75, 0, 10000);
        BOUNTY_WEREWOLF = builder.defineInRange("bountyWerewolf", 85, 0, 10000);
        SHARED_TEAM_BALANCE = builder.comment("If true, Trading Mat sales credit all online players.")
                .define("sharedTeamBalance", false);
        builder.pop();

        builder.push("module4_station_shop");
        GUNSMITH_ENTRIES = builder.comment(
                        "Gunsmith Merchant shop entries (Guns & Ammo).",
                        "Format: \"item_id|nbt_json|display_name|price|count\"")
                .defineListAllowEmpty(
                        List.of("gunsmithEntries"),
                        DeadRailsConfig::defaultGunsmithEntries,
                        obj -> obj instanceof String s && s.split("\\|", -1).length >= 4
                );

        GENERAL_STORE_ENTRIES = builder.comment("General Store Merchant shop entries (Fuel & Utility).")
                .defineListAllowEmpty(
                        List.of("generalStoreEntries"),
                        DeadRailsConfig::defaultGeneralStoreEntries,
                        obj -> obj instanceof String s && s.split("\\|", -1).length >= 4
                );

        DOCTOR_ENTRIES = builder.comment("Doctor Merchant shop entries (Medical supplies).")
                .defineListAllowEmpty(
                        List.of("doctorEntries"),
                        DeadRailsConfig::defaultDoctorEntries,
                        obj -> obj instanceof String s && s.split("\\|", -1).length >= 4
                );

        ENGINEER_ENTRIES = builder.comment("Engineer / Blacksmith Merchant shop entries (Train armor & Defense).")
                .defineListAllowEmpty(
                        List.of("engineerEntries"),
                        DeadRailsConfig::defaultEngineerEntries,
                        obj -> obj instanceof String s && s.split("\\|", -1).length >= 4
                );
        builder.pop();

        builder.push("module5_progression_and_spawning");
        BLOCKS_PER_KM = builder.defineInRange("blocksPerKm", 100.0, 10.0, 10000.0);
        GOAL_KM = builder.defineInRange("goalKm", 80.0, 1.0, 1000.0);
        CHECKPOINT_INTERVAL_KM = builder.defineInRange("checkpointIntervalKm", 10.0, 1.0, 1000.0);
        DAY_SPAWN_MULTIPLIER = builder.defineInRange("daySpawnMultiplier", 0.35, 0.0, 10.0);
        NIGHT_SPAWN_MULTIPLIER = builder.defineInRange("nightSpawnMultiplier", 2.0, 0.1, 20.0);
        BLOOD_MOON_SPAWN_MULTIPLIER = builder.defineInRange("bloodMoonSpawnMultiplier", 4.5, 0.1, 30.0);
        builder.pop();

        builder.push("module6_healing");
        BANDAGE_USE_TICKS = builder.defineInRange("bandageUseTicks", 40, 5, 200);
        BANDAGE_HEAL_PERCENT = builder.defineInRange("bandageHealPercent", 0.40, 0.05, 1.0);
        SNAKE_OIL_HEAL_PERCENT = builder.defineInRange("snakeOilHealPercent", 0.50, 0.05, 1.0);
        builder.pop();

        COMMON_SPEC = builder.build();
    }

    private static List<String> defaultGunsmithEntries() {
        return List.of(
                "tacz:modern_kinetic_gun|{GunId:\"tacz:deagle\"}|Deagle Revolver|35|1",
                "tacz:modern_kinetic_gun|{GunId:\"tacz:db_short\"}|DB-2 Shotgun|50|1",
                "tacz:modern_kinetic_gun|{GunId:\"tacz:sks_tactical\"}|SKS Tactical Rifle|75|1",
                "tacz:modern_kinetic_gun|{GunId:\"tacz:m700\"}|M700 Rifle|100|1",
                "tacz:modern_kinetic_gun|{GunId:\"tacz:minigun\"}|M134 Minigun|350|1",
                "tacz:ammo|{AmmoId:\"tacz:50ae\"}|.50 AE Ammo|15|12",
                "tacz:ammo|{AmmoId:\"tacz:12g\"}|12G Shells|18|8",
                "tacz:ammo|{AmmoId:\"tacz:762x39\"}|7.62x39mm Ammo|20|15",
                "tacz:ammo|{AmmoId:\"tacz:30_06\"}|.30-06 Sniper Ammo|25|10",
                "tacz:ammo|{AmmoId:\"tacz:308\"}|.308 Minigun Ammo|40|50"
        );
    }

    private static List<String> defaultGeneralStoreEntries() {
        return List.of(
                "minecraft:coal|{}|Coal|15|1",
                "deadrailscore:burlap_sack|{}|Burlap Sack|25|1"
        );
    }

    private static List<String> defaultDoctorEntries() {
        return List.of(
                "deadrailscore:bandage|{}|Bandage|10|1",
                "deadrailscore:snake_oil|{}|Snake Oil|25|1"
        );
    }

    private static List<String> defaultEngineerEntries() {
        return List.of(
                "deadrailscore:welder|{}|Welder|40|1",
                "deadrailscore:metal_sheet|{}|Metal Sheet|20|1",
                "deadrailscore:sentry_turret|{}|Turret|120|1"
        );
    }
}