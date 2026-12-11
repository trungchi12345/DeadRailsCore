package com.deadrailscore;

import com.deadrailscore.capability.PlayerEconomyCapability;
import com.deadrailscore.config.DeadRailsConfig;
import com.deadrailscore.module1_physics.GrabManager;
import com.deadrailscore.module3_economy.MobDropHandler;
import com.deadrailscore.module5_progression.HordeProgressionHandler;
import com.deadrailscore.network.NetworkHandler;
import com.deadrailscore.registry.ModBlockEntities;
import com.deadrailscore.registry.ModBlocks;
import com.deadrailscore.registry.ModCreativeTabs;
import com.deadrailscore.registry.ModItems;
import com.deadrailscore.registry.ModSounds;
import com.mojang.logging.LogUtils;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(DeadRailsCore.MOD_ID)
public class DeadRailsCore {
    public static final String MOD_ID = "deadrailscore";
    public static final Logger LOGGER = LogUtils.getLogger();

    public DeadRailsCore() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, DeadRailsConfig.COMMON_SPEC,
                "deadrailscore-common.toml");

        ModItems.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModBlockEntities.register(modEventBus);
        ModSounds.register(modEventBus);
        ModCreativeTabs.register(modEventBus);

        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::registerCapabilities);

        MinecraftForge.EVENT_BUS.register(GrabManager.class);
        MinecraftForge.EVENT_BUS.register(MobDropHandler.class);
        MinecraftForge.EVENT_BUS.register(HordeProgressionHandler.class);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(NetworkHandler::register);
        LOGGER.info("DeadRailsCore initialized: Module 1 (Physics Grabber) & Module 3 (Economy) active.");
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.register(PlayerEconomyCapability.class);
    }
}
