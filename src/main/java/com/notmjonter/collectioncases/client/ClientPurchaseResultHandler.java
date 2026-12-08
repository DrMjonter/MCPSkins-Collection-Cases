package com.notmjonter.collectioncases.client;

import com.notmjonter.collectioncases.network.PurchaseResultPayload;
import com.notmjonter.collectioncases.client.gui.PurchaseResultReceiver;

import net.minecraft.client.Minecraft;

public final class ClientPurchaseResultHandler {

    private ClientPurchaseResultHandler() {}


    public static void handle(
            PurchaseResultPayload payload
    ) {

        Minecraft minecraft =
                Minecraft.getInstance();


        if (minecraft.screen
                instanceof PurchaseResultReceiver receiver) {

            receiver.showPurchaseResult(
                    payload.collection(),
                    payload.result()
            );
        }
    }
}