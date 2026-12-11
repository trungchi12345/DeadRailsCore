package com.deadrailscore.module4_shop;

import com.deadrailscore.config.DeadRailsConfig;
import net.minecraft.network.chat.Component;

import java.util.List;
import java.util.function.Supplier;

public enum MerchantType {
    GUNSMITH("screen.deadrailscore.gunsmith_shop", DeadRailsConfig.GUNSMITH_ENTRIES::get),
    GENERAL_STORE("screen.deadrailscore.general_store_shop", DeadRailsConfig.GENERAL_STORE_ENTRIES::get),
    DOCTOR("screen.deadrailscore.doctor_shop", DeadRailsConfig.DOCTOR_ENTRIES::get),
    ENGINEER("screen.deadrailscore.engineer_shop", DeadRailsConfig.ENGINEER_ENTRIES::get);

    private final String titleKey;
    private final Supplier<List<? extends String>> entriesSupplier;

    MerchantType(String titleKey, Supplier<List<? extends String>> entriesSupplier) {
        this.titleKey = titleKey;
        this.entriesSupplier = entriesSupplier;
    }

    public Component getTitle() {
        return Component.translatable(titleKey);
    }

    public List<? extends String> getRawEntries() {
        return entriesSupplier.get();
    }
}