package com.notmjonter.collectioncases.client;

import com.notmjonter.collectioncases.CollectionCases;
import com.notmjonter.collectioncases.client.renderer.CollectionCaseRenderer;
import com.notmjonter.collectioncases.registry.ModBlockEntities;

import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;

@SuppressWarnings("removal")
@EventBusSubscriber(
        modid = CollectionCases.MOD_ID,
        bus = EventBusSubscriber.Bus.MOD,
        value = Dist.CLIENT
)
public final class ClientModEvents {

	public static final ModelResourceLocation COLLECTION_CASE_LID =
	        ModelResourceLocation.standalone(
	                ResourceLocation.fromNamespaceAndPath(
	                        CollectionCases.MOD_ID,
	                        "block/collection_case_lid"
	                )
	        );
	
	public static final ModelResourceLocation COLLECTION_CASE_BASE =
	        ModelResourceLocation.standalone(
	                ResourceLocation.fromNamespaceAndPath(
	                        CollectionCases.MOD_ID,
	                        "block/collection_case_base"
	                )
	        );

    @SubscribeEvent
    public static void registerAdditionalModels(
            ModelEvent.RegisterAdditional event
    ) {
        event.register(COLLECTION_CASE_BASE);
        event.register(COLLECTION_CASE_LID);
    }

    @SubscribeEvent
    public static void registerRenderers(
            EntityRenderersEvent.RegisterRenderers event
    ) {
        event.registerBlockEntityRenderer(ModBlockEntities.WEAPON_DISPLAY.get(),
                com.notmjonter.collectioncases.client.renderer.WeaponDisplayRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.DISPLAY_PODIUM.get(),
                com.notmjonter.collectioncases.client.renderer.DisplayPodiumRenderer::new);
        event.registerBlockEntityRenderer(
                ModBlockEntities.COLLECTION_CASE.get(),
                CollectionCaseRenderer::new
        );
    }

    @SubscribeEvent
    public static void registerScreens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) {
        event.register(com.notmjonter.collectioncases.registry.ModMenus.WEAPON_DISPLAY.get(),
                com.notmjonter.collectioncases.client.gui.WeaponDisplayScreen::new);
    }

    private ClientModEvents() {
    }
}