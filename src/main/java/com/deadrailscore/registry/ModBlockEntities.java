package com.deadrailscore.registry;

import com.deadrailscore.DeadRailsCore;
import com.deadrailscore.module1_physics.WeldedArmorBlockEntity;
import com.deadrailscore.module2_train.TrainBoilerBlockEntity;
import com.deadrailscore.module3_economy.TradingMatBlockEntity;
import com.deadrailscore.module5_progression.SentryTurretBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, DeadRailsCore.MOD_ID);

    public static final RegistryObject<BlockEntityType<WeldedArmorBlockEntity>> WELDED_ARMOR =
            BLOCK_ENTITIES.register("welded_armor", () ->
                    BlockEntityType.Builder.of(WeldedArmorBlockEntity::new, ModBlocks.WELDED_ARMOR.get()).build(null));

    public static final RegistryObject<BlockEntityType<TradingMatBlockEntity>> TRADING_MAT =
            BLOCK_ENTITIES.register("trading_mat", () ->
                    BlockEntityType.Builder.of(TradingMatBlockEntity::new, ModBlocks.TRADING_MAT.get()).build(null));

    public static final RegistryObject<BlockEntityType<TrainBoilerBlockEntity>> TRAIN_BOILER =
            BLOCK_ENTITIES.register("train_boiler", () ->
                    BlockEntityType.Builder.of(TrainBoilerBlockEntity::new, ModBlocks.TRAIN_BOILER.get()).build(null));

    public static final RegistryObject<BlockEntityType<SentryTurretBlockEntity>> SENTRY_TURRET =
            BLOCK_ENTITIES.register("sentry_turret", () ->
                    BlockEntityType.Builder.of(SentryTurretBlockEntity::new, ModBlocks.SENTRY_TURRET.get()).build(null));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}
