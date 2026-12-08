package com.notmjonter.collectioncases.registry;

import com.notmjonter.collectioncases.CollectionCases;
import com.notmjonter.collectioncases.block.CollectionCaseBlock;

import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.notmjonter.collectioncases.block.ArmoryComputerBlock;
public final class ModBlocks {

    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(CollectionCases.MOD_ID);

    public static final DeferredBlock<CollectionCaseBlock> COLLECTION_CASE =
            BLOCKS.registerBlock(
                    "collection_case",
                    CollectionCaseBlock::new,
                    BlockBehaviour.Properties.of()
                    .destroyTime(2.0F)
                    .explosionResistance(6.0F)
                    .sound(SoundType.METAL)
                    .noOcclusion()
            );
    public static final DeferredBlock<ArmoryComputerBlock>
    ARMORY_COMPUTER =
    BLOCKS.register(
            "armory_computer",
            () -> new ArmoryComputerBlock(
                    BlockBehaviour.Properties.of()
                            .strength(
                                    2.5F,
                                    6.0F
                            )
                            .sound(
                                    SoundType.METAL
                            )
                            .noOcclusion()
            )
    );

    public static final DeferredBlock<com.notmjonter.collectioncases.block.DisplayPodiumBlock> DISPLAY_PODIUM =
            BLOCKS.registerBlock("display_podium", com.notmjonter.collectioncases.block.DisplayPodiumBlock::new,
                    BlockBehaviour.Properties.of().strength(2.5F, 6.0F).sound(SoundType.METAL).noOcclusion());

    public static final DeferredBlock<com.notmjonter.collectioncases.block.WeaponDisplayBlock> WEAPON_DISPLAY =
            BLOCKS.registerBlock("weapon_display", com.notmjonter.collectioncases.block.WeaponDisplayBlock::new,
                    BlockBehaviour.Properties.of().strength(2.0F, 6.0F).sound(SoundType.METAL).noOcclusion());

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }

    private ModBlocks() {
    }
}