package com.deadrailscore.registry;

import com.deadrailscore.DeadRailsCore;
import com.deadrailscore.config.DeadRailsConfig;
import com.deadrailscore.module1_physics.BurlapSackItem;
import com.deadrailscore.module1_physics.WelderItem;
import com.deadrailscore.module3_economy.CorpseItem;
import com.deadrailscore.module3_economy.LootItem;
import com.deadrailscore.module6_survival.BandageItem;
import com.deadrailscore.module6_survival.SnakeOilItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, DeadRailsCore.MOD_ID);

    // Module 1: Tools & Weldable Materials
    public static final RegistryObject<Item> WELDER = ITEMS.register("welder",
            () -> new WelderItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> BURLAP_SACK = ITEMS.register("burlap_sack",
            () -> new BurlapSackItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> IRON_PLATE = ITEMS.register("iron_plate",
            () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> METAL_SHEET = ITEMS.register("metal_sheet",
            () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> WOODEN_PLANK = ITEMS.register("wooden_plank",
            () -> new Item(new Item.Properties().stacksTo(16)));

    // Module 3: Valuable Loot
    public static final RegistryObject<Item> GOLD_BAR = ITEMS.register("gold_bar",
            () -> new LootItem(new Item.Properties().stacksTo(1), DeadRailsConfig.VALUE_GOLD_BAR::get));
    public static final RegistryObject<Item> SILVER_CUP = ITEMS.register("silver_cup",
            () -> new LootItem(new Item.Properties().stacksTo(1), DeadRailsConfig.VALUE_SILVER_CUP::get));
    public static final RegistryObject<Item> PAINTING = ITEMS.register("painting",
            () -> new LootItem(new Item.Properties().stacksTo(1), DeadRailsConfig.VALUE_PAINTING::get));
    public static final RegistryObject<Item> MONEY_BAG = ITEMS.register("money_bag",
            () -> new LootItem(new Item.Properties().stacksTo(1), DeadRailsConfig.VALUE_MONEY_BAG::get));
    public static final RegistryObject<Item> BOND = ITEMS.register("bond",
            () -> new LootItem(new Item.Properties().stacksTo(1), DeadRailsConfig.VALUE_BOND::get));

    // Module 3: Monster & Outlaw Corpses
    public static final RegistryObject<Item> ZOMBIE_CORPSE = ITEMS.register("zombie_corpse",
            () -> new CorpseItem(new Item.Properties().stacksTo(1),
                    DeadRailsConfig.BOUNTY_ZOMBIE::get, DeadRailsConfig.FUEL_ZOMBIE_CORPSE::get));
    public static final RegistryObject<Item> BANDIT_CORPSE = ITEMS.register("bandit_corpse",
            () -> new CorpseItem(new Item.Properties().stacksTo(1),
                    DeadRailsConfig.BOUNTY_BANDIT::get, DeadRailsConfig.FUEL_BANDIT_CORPSE::get));
    public static final RegistryObject<Item> WOLF_CORPSE = ITEMS.register("wolf_corpse",
            () -> new CorpseItem(new Item.Properties().stacksTo(1),
                    DeadRailsConfig.BOUNTY_WOLF::get, DeadRailsConfig.FUEL_WOLF_CORPSE::get));
    public static final RegistryObject<Item> VAMPIRE_CORPSE = ITEMS.register("vampire_corpse",
            () -> new CorpseItem(new Item.Properties().stacksTo(1),
                    DeadRailsConfig.BOUNTY_VAMPIRE::get, DeadRailsConfig.FUEL_VAMPIRE_CORPSE::get));
    public static final RegistryObject<Item> WEREWOLF_CORPSE = ITEMS.register("werewolf_corpse",
            () -> new CorpseItem(new Item.Properties().stacksTo(1),
                    DeadRailsConfig.BOUNTY_WEREWOLF::get, DeadRailsConfig.FUEL_WEREWOLF_CORPSE::get));

    // Module 2: Fuel Items
    public static final RegistryObject<Item> NEWSPAPER = ITEMS.register("newspaper",
            () -> new Item(new Item.Properties().stacksTo(16)));

    // Module 4 & 6: Shop Weapons, Ammo & Medical
    public static final RegistryObject<Item> REVOLVER = ITEMS.register("revolver",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> RIFLE = ITEMS.register("rifle",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> SHOTGUN = ITEMS.register("shotgun",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> AMMO_BOX = ITEMS.register("ammo_box",
            () -> new Item(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> BANDAGE = ITEMS.register("bandage",
            () -> new BandageItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> SNAKE_OIL = ITEMS.register("snake_oil",
            () -> new SnakeOilItem(new Item.Properties().stacksTo(16)));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }
}
