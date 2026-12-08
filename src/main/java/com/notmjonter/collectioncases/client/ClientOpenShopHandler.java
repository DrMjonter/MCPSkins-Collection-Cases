package com.notmjonter.collectioncases.client;

import com.notmjonter.collectioncases.CollectionCases;
import com.notmjonter.collectioncases.client.gui.CollectionCaseShopScreen;
import com.notmjonter.collectioncases.network.OpenShopPayload;
import com.notmjonter.collectioncases.network.RequestShopPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = CollectionCases.MOD_ID, value = Dist.CLIENT)
public final class ClientOpenShopHandler {
    private static OpenShopPayload cachedCatalog;

    private ClientOpenShopHandler() {}

    public static void requestShop() {
        PacketDistributor.sendToServer(new RequestShopPayload(cachedCatalog == null ? "" : cachedCatalog.hash()));
    }

    public static void handle(OpenShopPayload payload) {
        if (payload.includesCatalog()) {
            cachedCatalog = payload;
        } else if (cachedCatalog == null || !cachedCatalog.hash().equals(payload.hash())) {
            requestShop();
            return;
        }
        // Rebuild the screen so ownership and item visuals use current client data.
        Minecraft.getInstance().setScreen(new CollectionCaseShopScreen(
                cachedCatalog.entries(), cachedCatalog.tabs()));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        cachedCatalog = null;
        ClientSkinPreviewHelper.clear();
    }
}
