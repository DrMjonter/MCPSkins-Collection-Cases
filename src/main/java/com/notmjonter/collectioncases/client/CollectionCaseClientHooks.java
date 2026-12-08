package com.notmjonter.collectioncases.client;

import com.notmjonter.collectioncases.client.gui.CollectionCasePreviewScreen;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

public final class CollectionCaseClientHooks {

    private CollectionCaseClientHooks() {
    }


    public static void openPreview(
            ItemStack caseStack
    ) {

        Minecraft.getInstance()
                .setScreen(
                        new CollectionCasePreviewScreen(
                                caseStack
                        )
                );
    }
}