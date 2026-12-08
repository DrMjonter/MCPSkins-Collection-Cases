package com.notmjonter.collectioncases.registry;

import com.notmjonter.collectioncases.CollectionCases;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {

    public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
            DeferredRegister.create(
                    BuiltInRegistries.SOUND_EVENT,
                    CollectionCases.MOD_ID
            );

    public static final DeferredHolder<SoundEvent, SoundEvent> CASE_OPEN =
            SOUND_EVENTS.register(
                    "case_open",
                    () -> SoundEvent.createVariableRangeEvent(
                            ResourceLocation.fromNamespaceAndPath(
                                    CollectionCases.MOD_ID,
                                    "case_open"
                            )
                    )
            );

    public static final DeferredHolder<SoundEvent, SoundEvent> CASE_CYCLE =
            SOUND_EVENTS.register(
                    "case_cycle",
                    () -> SoundEvent.createVariableRangeEvent(
                            ResourceLocation.fromNamespaceAndPath(
                                    CollectionCases.MOD_ID,
                                    "case_cycle"
                            )
                    )
            );
    public static final DeferredHolder<SoundEvent, SoundEvent> CASE_VANISH =
            SOUND_EVENTS.register(
                    "case_vanish",
                    () -> SoundEvent.createVariableRangeEvent(
                            ResourceLocation.fromNamespaceAndPath(
                                    CollectionCases.MOD_ID,
                                    "case_vanish"
                            )
                    )
            );

    public static final DeferredHolder<SoundEvent, SoundEvent> CASE_REVEAL_COMMON =
            SOUND_EVENTS.register(
                    "case_reveal_common",
                    () -> SoundEvent.createVariableRangeEvent(
                            ResourceLocation.fromNamespaceAndPath(
                                    CollectionCases.MOD_ID,
                                    "case_reveal_common"
                            )
                    )
            );

    public static final DeferredHolder<SoundEvent, SoundEvent> CASE_REVEAL_UNCOMMON =
            SOUND_EVENTS.register(
                    "case_reveal_uncommon",
                    () -> SoundEvent.createVariableRangeEvent(
                            ResourceLocation.fromNamespaceAndPath(
                                    CollectionCases.MOD_ID,
                                    "case_reveal_uncommon"
                            )
                    )
            );

    public static final DeferredHolder<SoundEvent, SoundEvent> CASE_REVEAL_RARE =
            SOUND_EVENTS.register(
                    "case_reveal_rare",
                    () -> SoundEvent.createVariableRangeEvent(
                            ResourceLocation.fromNamespaceAndPath(
                                    CollectionCases.MOD_ID,
                                    "case_reveal_rare"
                            )
                    )
            );

    public static final DeferredHolder<SoundEvent, SoundEvent> CASE_REVEAL_EPIC =
            SOUND_EVENTS.register(
                    "case_reveal_epic",
                    () -> SoundEvent.createVariableRangeEvent(
                            ResourceLocation.fromNamespaceAndPath(
                                    CollectionCases.MOD_ID,
                                    "case_reveal_epic"
                            )
                    )
            );

    public static final DeferredHolder<SoundEvent, SoundEvent> CASE_REVEAL_LEGENDARY =
            SOUND_EVENTS.register(
                    "case_reveal_legendary",
                    () -> SoundEvent.createVariableRangeEvent(
                            ResourceLocation.fromNamespaceAndPath(
                                    CollectionCases.MOD_ID,
                                    "case_reveal_legendary"
                            )
                    )
            );
    
    public static final DeferredHolder<SoundEvent, SoundEvent> BUTTON_HOVER =
            SOUND_EVENTS.register(
                    "button_hover",
                    () -> SoundEvent.createVariableRangeEvent(
                            ResourceLocation.fromNamespaceAndPath(
                                    CollectionCases.MOD_ID,
                                    "button_hover"
                            )
                    )
            );

    public static final DeferredHolder<SoundEvent, SoundEvent> BUTTON_CLICK_DENY =
            SOUND_EVENTS.register(
                    "button_click_deny",
                    () -> SoundEvent.createVariableRangeEvent(
                            ResourceLocation.fromNamespaceAndPath(
                                    CollectionCases.MOD_ID,
                                    "button_click_deny"
                            )
                    )
            );
    public static final DeferredHolder<SoundEvent, SoundEvent> BUTTON_CLICK_SUCCESS =
            SOUND_EVENTS.register(
                    "button_click_success",
                    () -> SoundEvent.createVariableRangeEvent(
                            ResourceLocation.fromNamespaceAndPath(
                                    CollectionCases.MOD_ID,
                                    "button_click_success"
                            )
                    )
            );
    
    public static final DeferredHolder<SoundEvent, SoundEvent> SHOP_OPEN =
            SOUND_EVENTS.register(
                    "shop_open",
                    () -> SoundEvent.createVariableRangeEvent(
                            ResourceLocation.fromNamespaceAndPath(
                                    CollectionCases.MOD_ID,
                                    "shop_open"
                            )
                    )
            );

    public static final DeferredHolder<SoundEvent, SoundEvent> SHOP_CLOSE =
            SOUND_EVENTS.register(
                    "shop_close",
                    () -> SoundEvent.createVariableRangeEvent(
                            ResourceLocation.fromNamespaceAndPath(
                                    CollectionCases.MOD_ID,
                                    "shop_close"
                            )
                    )
            );
    
    

    public static void register(IEventBus eventBus) {
        SOUND_EVENTS.register(eventBus);
    }

    private ModSounds() {
    }
}