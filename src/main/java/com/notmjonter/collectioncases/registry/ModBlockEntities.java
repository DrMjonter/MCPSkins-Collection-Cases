package com.notmjonter.collectioncases.registry;

import com.notmjonter.collectioncases.CollectionCases;
import com.notmjonter.collectioncases.blockentity.CollectionCaseBlockEntity;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {

    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(
                    BuiltInRegistries.BLOCK_ENTITY_TYPE,
                    CollectionCases.MOD_ID
            );

    public static final DeferredHolder<
            BlockEntityType<?>,
            BlockEntityType<CollectionCaseBlockEntity>
    > COLLECTION_CASE =
            BLOCK_ENTITY_TYPES.register(
                    "collection_case",
                    () -> BlockEntityType.Builder.of(
                            CollectionCaseBlockEntity::new,
                            ModBlocks.COLLECTION_CASE.get()
                    ).build(null)
            );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.notmjonter.collectioncases.blockentity.DisplayPodiumBlockEntity>> DISPLAY_PODIUM =
            BLOCK_ENTITY_TYPES.register("display_podium", () -> BlockEntityType.Builder.of(
                    com.notmjonter.collectioncases.blockentity.DisplayPodiumBlockEntity::new,
                    ModBlocks.DISPLAY_PODIUM.get()).build(null));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<com.notmjonter.collectioncases.blockentity.WeaponDisplayBlockEntity>> WEAPON_DISPLAY =
            BLOCK_ENTITY_TYPES.register("weapon_display", () -> BlockEntityType.Builder.of(
                    com.notmjonter.collectioncases.blockentity.WeaponDisplayBlockEntity::new,
                    ModBlocks.WEAPON_DISPLAY.get()).build(null));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITY_TYPES.register(eventBus);
    }

    private ModBlockEntities() {
    }
}