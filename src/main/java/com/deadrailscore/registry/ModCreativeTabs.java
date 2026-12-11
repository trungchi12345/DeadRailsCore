package com.deadrailscore.registry;

import com.deadrailscore.DeadRailsCore;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DeadRailsCore.MOD_ID);

    public static final RegistryObject<CreativeModeTab> DEAD_RAILS_TAB =
            CREATIVE_MODE_TABS.register("deadrailscore_tab", () -> CreativeModeTab.builder()
                    .icon(() -> new ItemStack(ModItems.GOLD_BAR.get()))
                    .title(Component.translatable("creativetab.deadrailscore"))
                    .displayItems((params, output) -> {
                        output.accept(ModItems.WELDER.get());
                        output.accept(ModItems.BURLAP_SACK.get());
                        output.accept(ModItems.IRON_PLATE.get());
                        output.accept(ModItems.METAL_SHEET.get());
                        output.accept(ModItems.WOODEN_PLANK.get());
                        output.accept(ModBlocks.TRADING_MAT.get());
                        output.accept(ModBlocks.TRAIN_BOILER.get());
                        output.accept(ModBlocks.GUNSMITH_MERCHANT.get());
                        output.accept(ModBlocks.GENERAL_STORE_MERCHANT.get());
                        output.accept(ModBlocks.DOCTOR_MERCHANT.get());
                        output.accept(ModBlocks.ENGINEER_MERCHANT.get());
                        output.accept(ModBlocks.SENTRY_TURRET.get());
                        output.accept(ModItems.NEWSPAPER.get());
                        output.accept(ModItems.REVOLVER.get());
                        output.accept(ModItems.RIFLE.get());
                        output.accept(ModItems.SHOTGUN.get());
                        output.accept(ModItems.AMMO_BOX.get());
                        output.accept(ModItems.BANDAGE.get());
                        output.accept(ModItems.SNAKE_OIL.get());
                        output.accept(ModItems.GOLD_BAR.get());
                        output.accept(ModItems.SILVER_CUP.get());
                        output.accept(ModItems.PAINTING.get());
                        output.accept(ModItems.MONEY_BAG.get());
                        output.accept(ModItems.BOND.get());
                        output.accept(ModItems.ZOMBIE_CORPSE.get());
                        output.accept(ModItems.BANDIT_CORPSE.get());
                        output.accept(ModItems.WOLF_CORPSE.get());
                        output.accept(ModItems.VAMPIRE_CORPSE.get());
                        output.accept(ModItems.WEREWOLF_CORPSE.get());
                    })
                    .build());

    public static void register(IEventBus eventBus) {
        CREATIVE_MODE_TABS.register(eventBus);
    }
}
