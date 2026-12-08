package com.notmjonter.collectioncases.network;

import com.notmjonter.collectioncases.CollectionCases;
import com.notmjonter.collectioncases.caseopening.CaseDefinitionManager;
import com.notmjonter.collectioncases.compat.MCPSkinsCompat;
import com.notmjonter.collectioncases.config.ServerConfig;
import com.notmjonter.collectioncases.registry.ModDataComponents;
import com.notmjonter.collectioncases.registry.ModItems;
import com.notmjonter.collectioncases.shop.CollectionShopEntry;
import com.notmjonter.collectioncases.shop.CurrencyManager;
import com.notmjonter.collectioncases.shop.ShopCatalogService;
import com.notmjonter.collectioncases.shop.ShopDefinitionManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

@SuppressWarnings("removal")
@EventBusSubscriber(modid = CollectionCases.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class ModPayloads {
    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("6");
        registrar.playToClient(CaseOddsPayload.TYPE, CaseOddsPayload.STREAM_CODEC,
                (payload, context) -> com.notmjonter.collectioncases.client.ClientCaseOddsHandler.handle(payload));
        registrar.playToServer(RequestCaseOddsPayload.TYPE, RequestCaseOddsPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        PacketDistributor.sendToPlayer(player, new CaseOddsPayload(payload.collection(),
                                com.notmjonter.collectioncases.caseopening.CaseRoller.rarityChances(payload.collection())));
                    }
                });
        // Register both directions on dedicated servers as well as clients.
        registrar.playToClient(OpenShopPayload.TYPE, OpenShopPayload.STREAM_CODEC,
                (payload, context) -> com.notmjonter.collectioncases.client.ClientOpenShopHandler.handle(payload));
        registrar.playToClient(PurchaseResultPayload.TYPE, PurchaseResultPayload.STREAM_CODEC,
                (payload, context) -> com.notmjonter.collectioncases.client.ClientPurchaseResultHandler.handle(payload));
        registrar.playToServer(PurchaseCasePayload.TYPE, PurchaseCasePayload.STREAM_CODEC,
                ModPayloads::handlePurchase);
        registrar.playToServer(RequestShopPayload.TYPE, RequestShopPayload.STREAM_CODEC,
                (payload, context) -> {
                    if (context.player() instanceof ServerPlayer player) {
                        ShopCatalogService.openFor(player, payload.hash());
                    }
                });
    }

    private static void handlePurchase(PurchaseCasePayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        String id = payload.collection();
        int price;
        ItemStack reward;

        // Resolve the item, count and price from current server data, never from the client.
        if (payload.itemEntry()) {
            CollectionShopEntry entry = id.equals(CollectionShopEntry.CASE_KEY_ID)
                    ? CollectionShopEntry.caseKey(ServerConfig.CASE_KEY_PRICE.get())
                    : ShopDefinitionManager.getEntry(id);
            if (entry == null) {
                reply(player, id, PurchaseResultPayload.UNAVAILABLE);
                return;
            }
            reward = com.notmjonter.collectioncases.shop.ShopItemStacks.create(entry, player.registryAccess());
            if (reward.isEmpty()) {
                reply(player, id, PurchaseResultPayload.UNAVAILABLE);
                return;
            }
            price = entry.price();
        } else {
            var collection = MCPSkinsCompat.resolveCollection(id);
            if (collection.isEmpty()) {
                reply(player, id, PurchaseResultPayload.UNAVAILABLE);
                return;
            }
            var definition = CaseDefinitionManager.INSTANCE.getDefinition(collection.get());
            price = definition.price();
            reward = new ItemStack(ModItems.COLLECTION_CASE.get());
            reward.set(ModDataComponents.COLLECTION.get(), collection.get());
            reward.set(ModDataComponents.CASE_COLOR.get(), definition.caseColor());
        }
        if (price <= 0) {
            reply(player, id, PurchaseResultPayload.UNAVAILABLE);
            return;
        }
        if (!CurrencyManager.tryPay(player, price)) {
            reply(player, id, CurrencyManager.getTotalValue(player) < price
                    ? PurchaseResultPayload.NOT_ENOUGH : PurchaseResultPayload.NEED_EXACT);
            return;
        }

        // Drop any remainder if the inventory is full.
        if (!player.getInventory().add(reward)) {
            player.drop(reward, false);
        }
        player.containerMenu.broadcastChanges();
        reply(player, id, PurchaseResultPayload.SUCCESS);
    }

    private static void reply(ServerPlayer player, String id, byte result) {
        PacketDistributor.sendToPlayer(player, new PurchaseResultPayload(id, result));
    }

    private ModPayloads() {}
}
