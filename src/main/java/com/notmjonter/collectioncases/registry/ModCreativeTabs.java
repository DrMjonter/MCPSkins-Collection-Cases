package com.notmjonter.collectioncases.registry;

import com.notmjonter.collectioncases.CollectionCases;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CollectionCases.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> COLLECTION_CASES =
            TABS.register("collection_cases", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.collectioncases"))
                    .icon(ModCreativeTabs::createIcon)
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.ARMORY_COMPUTER.get());
                        output.accept(ModItems.CASE_KEY.get());
                        output.accept(ModItems.DISPLAY_PODIUM.get());
                        output.accept(ModItems.WEAPON_DISPLAY.get());
                    })
                    .build());

    private static ItemStack createIcon() {
        ItemStack icon = new ItemStack(ModItems.COLLECTION_CASE.get());
        int color = Mth.hsvToRgb(RandomSource.create().nextFloat(), 0.45F, 0.95F);
        icon.set(ModDataComponents.CASE_COLOR.get(), color);
        return icon;
    }

    public static void register(IEventBus eventBus) {
        TABS.register(eventBus);
    }

    private ModCreativeTabs() {
    }
}
