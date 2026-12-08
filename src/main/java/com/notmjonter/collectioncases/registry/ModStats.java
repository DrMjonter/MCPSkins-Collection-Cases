package com.notmjonter.collectioncases.registry;

import com.notmjonter.collectioncases.CollectionCases;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.stats.StatFormatter;
import net.minecraft.stats.Stats;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModStats {
    private static final DeferredRegister<ResourceLocation> STATS =
            DeferredRegister.create(Registries.CUSTOM_STAT, CollectionCases.MOD_ID);

    public static final DeferredHolder<ResourceLocation, ResourceLocation> CASES_OPENED =
            STATS.register("cases_opened", () -> ResourceLocation.fromNamespaceAndPath(
                    CollectionCases.MOD_ID, "cases_opened"));

    public static void register(IEventBus eventBus) {
        STATS.register(eventBus);
        eventBus.addListener(ModStats::setup);
    }

    private static void setup(FMLCommonSetupEvent event) {
        // Register on both sides so the General statistics list knows about the counter.
        event.enqueueWork(() -> Stats.CUSTOM.get(CASES_OPENED.get(), StatFormatter.DEFAULT));
    }

    private ModStats() {}
}
