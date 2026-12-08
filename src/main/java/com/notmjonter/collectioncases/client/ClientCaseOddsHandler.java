package com.notmjonter.collectioncases.client;

import com.notmjonter.collectioncases.network.CaseOddsPayload;
import com.notmjonter.collectioncases.client.gui.CollectionCasePreviewScreen;
import net.minecraft.client.Minecraft;

public final class ClientCaseOddsHandler {
    public static void handle(CaseOddsPayload payload) {
        if (Minecraft.getInstance().screen instanceof CollectionCasePreviewScreen screen) {
            screen.setRarityChances(payload.collection(), payload.chances());
        }
    }
    private ClientCaseOddsHandler() {}
}
