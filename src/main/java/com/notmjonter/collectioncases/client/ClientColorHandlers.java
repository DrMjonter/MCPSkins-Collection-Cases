package com.notmjonter.collectioncases.client;

import com.notmjonter.collectioncases.CollectionCases;
import com.notmjonter.collectioncases.blockentity.CollectionCaseBlockEntity;
import com.notmjonter.collectioncases.registry.ModBlocks;
import com.notmjonter.collectioncases.registry.ModDataComponents;
import com.notmjonter.collectioncases.registry.ModItems;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

@SuppressWarnings("removal")
@EventBusSubscriber(
        modid = CollectionCases.MOD_ID,
        bus = EventBusSubscriber.Bus.MOD,
        value = Dist.CLIENT
)
public final class ClientColorHandlers {

    @SubscribeEvent
    public static void registerBlockColors(
            RegisterColorHandlersEvent.Block event
    ) {

        event.register(
                (state, level, pos, tintIndex) -> {

                    if (tintIndex != 0) {
                        return 0xFFFFFFFF;
                    }

                    if (level != null
                            && pos != null
                            && level.getBlockEntity(pos)
                                    instanceof CollectionCaseBlockEntity caseEntity) {

                        return 0xFF000000
                                | caseEntity.getCaseColor();
                    }

                    return 0xFFFFFFFF;
                },

                ModBlocks.COLLECTION_CASE.get()
        );
    }

    @SubscribeEvent
    public static void registerItemColors(
            RegisterColorHandlersEvent.Item event
    ) {

        event.register(
                (stack, tintIndex) -> {

                    if (tintIndex != 0) {
                        return 0xFFFFFFFF;
                    }

                    Integer color =
                            stack.get(
                                    ModDataComponents.CASE_COLOR.get()
                            );

                    return 0xFF000000
                            | (color == null
                                    ? 0xFFFFFF
                                    : color);
                },

                ModItems.COLLECTION_CASE.get()
        );
    }

    private ClientColorHandlers() {
    }
}