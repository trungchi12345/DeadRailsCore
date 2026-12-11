package com.deadrailscore.registry;

import com.deadrailscore.DeadRailsCore;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, DeadRailsCore.MOD_ID);

    public static final RegistryObject<SoundEvent> CASH_REGISTER = register("cash_register");
    public static final RegistryObject<SoundEvent> WELDER_SPARK = register("welder_spark");
    public static final RegistryObject<SoundEvent> SACK_STORE = register("sack_store");
    public static final RegistryObject<SoundEvent> SACK_DUMP = register("sack_dump");

    private static RegistryObject<SoundEvent> register(String name) {
        return SOUND_EVENTS.register(name, () ->
                SoundEvent.createVariableRangeEvent(new ResourceLocation(DeadRailsCore.MOD_ID, name)));
    }

    public static void register(IEventBus eventBus) {
        SOUND_EVENTS.register(eventBus);
    }
}
