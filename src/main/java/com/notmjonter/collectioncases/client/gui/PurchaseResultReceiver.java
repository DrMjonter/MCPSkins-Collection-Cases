package com.notmjonter.collectioncases.client.gui;

public interface PurchaseResultReceiver {

    void showPurchaseResult(
            String collection,
            byte result
    );
}