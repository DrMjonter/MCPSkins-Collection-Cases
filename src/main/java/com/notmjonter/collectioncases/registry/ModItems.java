package com.notmjonter.collectioncases.registry;

import com.notmjonter.collectioncases.CollectionCases;
import com.notmjonter.collectioncases.item.CollectionCaseItem;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {

    public static final DeferredRegister.Items ITEMS =
            DeferredRegister.createItems(CollectionCases.MOD_ID);

    public static final DeferredItem<Item> CASE_KEY =
            ITEMS.registerSimpleItem("case_key", new Item.Properties());

    public static final DeferredItem<CollectionCaseItem> COLLECTION_CASE =
            ITEMS.registerItem(
                    "collection_case",
                    properties -> new CollectionCaseItem(
                            ModBlocks.COLLECTION_CASE.get(),
                            properties
                    )
            );
    
    public static final DeferredItem<BlockItem>
    ARMORY_COMPUTER =
    ITEMS.register(
            "armory_computer",
            () -> new BlockItem(
                    ModBlocks.ARMORY_COMPUTER.get(),
                    new Item.Properties().rarity(Rarity.UNCOMMON)
            )
    );

    public static final DeferredItem<BlockItem> DISPLAY_PODIUM = ITEMS.register("display_podium",
            () -> new BlockItem(ModBlocks.DISPLAY_PODIUM.get(), new Item.Properties()));

    public static final DeferredItem<BlockItem> WEAPON_DISPLAY = ITEMS.register("weapon_display",
            () -> new BlockItem(ModBlocks.WEAPON_DISPLAY.get(), new Item.Properties()));

    public static void register(IEventBus eventBus) {
        ITEMS.register(eventBus);
    }

    private ModItems() {
    }
}
