package com.notmjonter.collectioncases.registry;

import com.mojang.serialization.Codec;
import com.notmjonter.collectioncases.CollectionCases;

import net.minecraft.core.component.DataComponentType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModDataComponents {

    @SuppressWarnings("removal")
	public static final DeferredRegister.DataComponents DATA_COMPONENTS =
            DeferredRegister.createDataComponents(CollectionCases.MOD_ID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> COLLECTION =
            DATA_COMPONENTS.registerComponentType(
                    "collection",
                    builder -> builder
                            .persistent(Codec.STRING)
            );
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>>
    	CASE_COLOR =
    		DATA_COMPONENTS.registerComponentType(
    				"case_color",
    				builder -> builder.persistent(
    						Codec.INT
    						)
    );

    public static void register(IEventBus eventBus) {
        DATA_COMPONENTS.register(eventBus);
    }

    private ModDataComponents() {
    }
}