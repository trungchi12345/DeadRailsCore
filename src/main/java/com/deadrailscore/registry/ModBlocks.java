package com.deadrailscore.registry;

import com.deadrailscore.DeadRailsCore;
import com.deadrailscore.module1_physics.WeldedArmorBlock;
import com.deadrailscore.module2_train.TrainBoilerBlock;
import com.deadrailscore.module3_economy.TradingMatBlock;
import com.deadrailscore.module4_shop.StationMerchantBlock;
import com.deadrailscore.module5_progression.SentryTurretBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import com.deadrailscore.module4_shop.MerchantType;
import java.util.function.Supplier;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, DeadRailsCore.MOD_ID);

    public static final RegistryObject<Block> WELDED_ARMOR = registerBlock("welded_armor",
            () -> new WeldedArmorBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(4.5f, 8.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    public static final RegistryObject<Block> TRADING_MAT = registerBlock("trading_mat",
            () -> new TradingMatBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_GREEN)
                    .strength(1.5f)
                    .sound(SoundType.WOOL)
                    .noOcclusion()));

    public static final RegistryObject<Block> TRAIN_BOILER = registerBlock("train_boiler",
            () -> new TrainBoilerBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(5.0f, 10.0f)
                    .sound(SoundType.METAL)
                    .lightLevel(state -> state.getValue(TrainBoilerBlock.LIT) ? 13 : 0)));

    public static final RegistryObject<Block> GUNSMITH_MERCHANT = registerBlock("gunsmith_merchant",
            () -> new StationMerchantBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(3.0f)
                    .sound(SoundType.METAL), MerchantType.GUNSMITH));

    public static final RegistryObject<Block> GENERAL_STORE_MERCHANT = registerBlock("general_store_merchant",
            () -> new StationMerchantBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(3.0f)
                    .sound(SoundType.WOOD), MerchantType.GENERAL_STORE));

    public static final RegistryObject<Block> DOCTOR_MERCHANT = registerBlock("doctor_merchant",
            () -> new StationMerchantBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SNOW)
                    .strength(3.0f)
                    .sound(SoundType.WOOD), MerchantType.DOCTOR));

    public static final RegistryObject<Block> ENGINEER_MERCHANT = registerBlock("engineer_merchant",
            () -> new StationMerchantBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_ORANGE)
                    .strength(3.0f)
                    .sound(SoundType.METAL), MerchantType.ENGINEER));
    public static final RegistryObject<Block> SENTRY_TURRET = registerBlock("sentry_turret",
            () -> new SentryTurretBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .strength(4.0f, 8.0f)
                    .sound(SoundType.METAL)
                    .noOcclusion()));

    private static <T extends Block> RegistryObject<T> registerBlock(String name, Supplier<T> block) {
        RegistryObject<T> registered = BLOCKS.register(name, block);
        ModItems.ITEMS.register(name, () -> new BlockItem(registered.get(), new Item.Properties()));
        return registered;
    }

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
