package com.notmjonter.collectioncases.shop;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.notmjonter.collectioncases.network.OpenShopPayload;
import com.notmjonter.collectioncases.network.PurchaseCasePayload;
import io.netty.buffer.Unpooled;
import net.minecraft.resources.ResourceLocation;

public final class ShopDataChecks {
    public static void main(String[] args) throws Exception {
        ShopDefinitionManager.loadEntries(Map.of(
                ResourceLocation.parse("test:medical"), JsonParser.parseString("""
                    {"item":"lrtactical:consumable","price":100,"components":{
                    "minecraft:custom_data":{"ConsumableId":"lrtactical:cms"},"minecraft:max_damage":5}}
                    """)), id -> 1);
        var medical = ShopDefinitionManager.getEntry("test:medical");
        check(medical != null && medical.components().contains("lrtactical:cms"),
                "Medical variant and durability survive datapack loading");
        var medicalBuffer = Unpooled.buffer();
        try {
            CollectionShopEntry.STREAM_CODEC.encode(medicalBuffer, medical);
            check(medical.equals(CollectionShopEntry.STREAM_CODEC.decode(medicalBuffer)),
                    "Medical components survive catalog networking");
            var ordinary = new CollectionShopEntry(medical.collection(), medical.caseColor(), medical.price(),
                    medical.shopIcon(), medical.title(), medical.description(), medical.itemId(),
                    medical.count(), medical.tab(), medical.gunId());
            check(!new OpenShopPayload(List.of(medical), List.of()).hash()
                    .equals(new OpenShopPayload(List.of(ordinary), List.of()).hash()),
                    "Component changes invalidate the catalog cache");
        } finally {
            medicalBuffer.release();
        }
        check(!com.notmjonter.collectioncases.compat.NumismaticsCompat.supportsBankCurrency(
                Map.of("minecraft:emerald", 1, "minecraft:diamond", 16)), "Default currencies cannot spend bank coins");
        check(com.notmjonter.collectioncases.compat.NumismaticsCompat.supportsBankCurrency(
                Map.of("numismatics:cog", 64)), "Native coin currency enables bank payments");
        check(!com.notmjonter.collectioncases.compat.NumismaticsCompat.supportsBankCurrency(
                Map.of("numismatics:cog", 1)), "Different coin valuation cannot spend bank Spurs");
        check(!com.notmjonter.collectioncases.compat.NumismaticsCompat.supportsBankCurrency(Map.of()),
                "Empty currencies disable bank payments");
        double chance = com.notmjonter.collectioncases.caseopening.CaseRoller.rarityChance(
                Map.of("common", 80, "rare", 20), "rare");
        check(Math.abs(chance - 0.20D) < 0.000001D, "Reveal chance is the entire rarity probability");
        check(com.notmjonter.collectioncases.caseopening.CaseRoller.rarityChance(
                Map.of("rare", 20), "rare") == 1.0D,
                "Single eligible rarity has a 100 percent chance");
        var oddsDefinition = new com.notmjonter.collectioncases.caseopening.CaseDefinition(
                Map.of("common", 80, "rare", 20, "legendary", 50), java.util.Set.of("excluded"),
                0, 100, "", "", "", true);
        var odds = com.notmjonter.collectioncases.caseopening.CaseRoller.rarityChances(oddsDefinition, List.of(
                new com.notmjonter.collectioncases.compat.MCPSkinsCompat.SkinInfo("excluded", "A", "common", "test", 1),
                new com.notmjonter.collectioncases.compat.MCPSkinsCompat.SkinInfo("eligible", "B", "rare", "test", 1)));
        check(odds.get("common") == 0.0D && odds.get("rare") == 1.0D,
                "Preview odds exclude empty rarities and excluded skins");
        var oddsBuffer = Unpooled.buffer();
        try {
            var oddsPayload = new com.notmjonter.collectioncases.network.CaseOddsPayload("test", odds);
            com.notmjonter.collectioncases.network.CaseOddsPayload.STREAM_CODEC.encode(oddsBuffer, oddsPayload);
            check(oddsPayload.equals(com.notmjonter.collectioncases.network.CaseOddsPayload.STREAM_CODEC.decode(oddsBuffer)),
                    "Preview odds network round trip");
        } finally { oddsBuffer.release(); }
        Method loadTabs = ShopDefinitionManager.class.getDeclaredMethod("loadTabs", Map.class);
        loadTabs.setAccessible(true);

        loadTabs.invoke(null, Map.of(id("test:equipment"), json("{\"title\":\"Equipment\",\"order\":5}")));
        check(ShopDefinitionManager.getTabs().stream().map(ShopTab::id).toList().equals(
                List.of(ShopTab.TOOLS, "test:equipment", ShopTab.CASES, ShopTab.MISC)), "Tab ordering");

        ShopDefinitionManager.loadEntries(Map.of(
                id("test:torches"), json("{\"item\":\"minecraft:torch\",\"count\":16,\"price\":8}"),
                id("test:equipment"), json("{\"item\":\"minecraft:iron_pickaxe\",\"tab\":\"test:equipment\"}"),
                id("test:missing"), json("{\"item\":\"missing_mod:no_item\"}"),
                id("test:oversized"), json("{\"item\":\"minecraft:iron_pickaxe\",\"count\":2}"),
                id("test:fractional"), json("{\"item\":\"minecraft:torch\",\"price\":1.5}"),
                id("test:unknown_tab"), json("{\"item\":\"minecraft:torch\",\"tab\":\"test:absent\"}")), itemId -> switch (itemId.toString()) {
                    case "minecraft:torch" -> 64;
                    case "minecraft:iron_pickaxe" -> 1;
                    default -> 0;
                });
        check(ShopDefinitionManager.getEntries().size() == 2, "Skip missing, invalid and unassigned entries");
        CollectionShopEntry torches = ShopDefinitionManager.getEntry("test:torches");
        check(torches.count() == 16 && torches.price() == 8 && torches.tab().equals(ShopTab.MISC), "Misc defaults and bundle");
        check(!torches.isCase(), "Item entry classification");
        check(ShopDefinitionManager.getEntry("test:equipment").price() == 100, "Default price");
        check(ShopDefinitionManager.getEntry("test:unknown_tab") == null, "Unknown tabs cannot be purchased");

        CollectionShopEntry caseEntry = new CollectionShopEntry("Example", 0xABCDEF, 128, "", "", "");
        check(caseEntry.isCase() && caseEntry.tab().equals(ShopTab.CASES), "Existing case constructor");
        var key = CollectionShopEntry.caseKey(128);
        check(!key.isCase() && key.tab().equals(ShopTab.TOOLS), "Key classification");
        var gun = new CollectionShopEntry("test:ak47", 0xFFFFFF, 1024, "", "AK-47", "",
                "tacz:modern_kinetic_gun", 1, "test:weapons", "tacz:ak47");
        var catalog = new OpenShopPayload(List.of(torches, key, caseEntry, gun), ShopDefinitionManager.getTabs());
        var buffer = Unpooled.buffer();
        try {
            OpenShopPayload.STREAM_CODEC.encode(buffer, catalog);
            check(catalog.equals(OpenShopPayload.STREAM_CODEC.decode(buffer)), "Catalog network round trip");
            check(!buffer.isReadable(), "Catalog consumes all encoded fields");
            var unchanged = catalog.withoutCatalog();
            OpenShopPayload.STREAM_CODEC.encode(buffer, unchanged);
            check(unchanged.equals(OpenShopPayload.STREAM_CODEC.decode(buffer)), "Hash-only response round trip");
            check(!unchanged.includesCatalog() && unchanged.entries().isEmpty() && unchanged.tabs().isEmpty(),
                    "Unchanged catalogs send no listings");
            var request = new com.notmjonter.collectioncases.network.RequestShopPayload(catalog.hash());
            com.notmjonter.collectioncases.network.RequestShopPayload.STREAM_CODEC.encode(buffer, request);
            check(request.equals(com.notmjonter.collectioncases.network.RequestShopPayload.STREAM_CODEC.decode(buffer)),
                    "Cached hash request round trip");
            check(catalog.hash().equals(new OpenShopPayload(catalog.entries(), catalog.tabs()).hash()),
                    "Identical catalogs have stable hashes");
            check(!catalog.hash().equals(new OpenShopPayload(List.of(torches, CollectionShopEntry.caseKey(129), caseEntry, gun),
                    catalog.tabs()).hash()), "Price changes invalidate the catalog");
            check(!catalog.hash().equals(new OpenShopPayload(catalog.entries(), List.of(new ShopTab(ShopTab.MISC, "Changed", 20))).hash()),
                    "Tab changes invalidate the catalog");
            check(!catalog.hash().equals(new OpenShopPayload(List.of(key), catalog.tabs()).hash()),
                    "Removed listings invalidate the catalog");
            check(!buffer.isReadable(), "Cache packets consume all encoded fields");

            var purchase = new PurchaseCasePayload("test:torches", true);
            PurchaseCasePayload.STREAM_CODEC.encode(buffer, purchase);
            check(purchase.equals(PurchaseCasePayload.STREAM_CODEC.decode(buffer)), "Item purchase network round trip");
            check(!new PurchaseCasePayload("Example").itemEntry(), "Case preview purchases remain case purchases");
        } finally {
            buffer.release();
        }

        loadTabs.invoke(null, Map.of());
        check(ShopDefinitionManager.getEntry("test:equipment") == null, "Removed tabs disable their entries");
        ShopDefinitionManager.loadEntries(Map.of(), itemId -> 0);
        check(ShopDefinitionManager.getEntry("test:torches") == null, "Removed entries cannot be purchased");
        check(ShopDefinitionManager.getTabs().size() == 3, "Built-in tabs survive reload");
        String weaponFields = "\"item\":\"tacz:modern_kinetic_gun\",\"gun_id\":\"tacz:ak47\"";
        ShopDefinitionManager.loadEntries(Map.of(
                id("test:default_off"), json("{" + weaponFields + ",\"price\":128}"),
                id("test:disabled"), json("{" + weaponFields + ",\"enabled\":false,\"price\":128}"),
                id("test:no_price"), json("{" + weaponFields + ",\"enabled\":true}"),
                id("test:zero_price"), json("{" + weaponFields + ",\"enabled\":true,\"price\":0}"),
                id("test:enabled"), json("{" + weaponFields + ",\"enabled\":true,\"price\":128}")), itemId -> 1);
        check(ShopDefinitionManager.getEntries().size() == 1, "Only explicitly enabled and priced weapons are listed");
        check(ShopDefinitionManager.getEntry("test:enabled").price() == 128, "Individual weapon price");
        ShopDefinitionManager.loadEntries(Map.of(id("test:enabled"),
                json("{" + weaponFields + ",\"enabled\":false,\"price\":128}")), itemId -> 1);
        check(ShopDefinitionManager.getEntry("test:enabled") == null, "Disabling a weapon removes purchase access on reload");
        CurrencyPaymentChecks.run();
        System.out.println("Exchange shop checks passed.");
    }

    private static ResourceLocation id(String value) {
        return ResourceLocation.parse(value);
    }

    private static JsonElement json(String value) {
        return JsonParser.parseString(value);
    }

    private static void check(boolean condition, String description) {
        if (!condition) {
            throw new AssertionError(description);
        }
    }
}
