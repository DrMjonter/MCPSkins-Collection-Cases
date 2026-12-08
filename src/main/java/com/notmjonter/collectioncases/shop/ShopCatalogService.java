package com.notmjonter.collectioncases.shop;

import java.util.ArrayList;
import java.util.List;

import com.notmjonter.collectioncases.caseopening.CaseDefinitionManager;
import com.notmjonter.collectioncases.compat.MCPSkinsCompat;
import com.notmjonter.collectioncases.network.OpenShopPayload;

import net.minecraft.server.level.ServerPlayer;

import net.neoforged.neoforge.network.PacketDistributor;

public final class ShopCatalogService {

    private ShopCatalogService() {
    }


    public static void openFor(
            ServerPlayer player
    ) {

        openFor(player, null);
    }

    public static void openFor(ServerPlayer player, String clientHash) {
        List<CollectionShopEntry> entries =
                new ArrayList<>();

        entries.add(CollectionShopEntry.caseKey(
                com.notmjonter.collectioncases.config.ServerConfig.CASE_KEY_PRICE.get()));


        for (String collection :
                MCPSkinsCompat.getCollectionNames()) {

            if (collection == null
                    || collection.isBlank()) {

                continue;
            }


            var definition =
                    CaseDefinitionManager.INSTANCE
                            .getDefinition(
                                    collection
                            );


            entries.add(
                    new CollectionShopEntry(
                            collection,
                            definition.caseColor(),
                            definition.price(),
                            safe(definition.shopIcon()),
                            safe(definition.title()),
                            safe(definition.description())
                    )
            );
        }


        for (CollectionShopEntry entry : ShopDefinitionManager.getEntries()) {
            if (!ShopItemStacks.create(entry, player.registryAccess()).isEmpty()) {
                entries.add(entry);
            }
        }

        entries.sort(java.util.Comparator.comparing(CollectionShopEntry::collection));
        var catalog = new OpenShopPayload(List.copyOf(entries), ShopDefinitionManager.getTabs());
        // Terminal clicks check the hash before sending the full catalog.
        PacketDistributor.sendToPlayer(player,
                clientHash == null || catalog.hash().equals(clientHash) ? catalog.withoutCatalog() : catalog);

    }


    private static String safe(
            String value
    ) {

        return value == null
                ? ""
                : value;
    }
}
